#!/usr/bin/env python3
"""Regressão da busca na interface estática, com todas as APIs interceptadas.

Uso (frontend estático já servido localmente):
  python tools/testar_busca_solicitacao.py --base-url http://127.0.0.1:3090
  python tools/testar_busca_solicitacao.py --case sessao

Requer Python/Playwright e /usr/bin/chromium. Não inicia servidor, não compila,
não usa credenciais reais e não acessa API/banco de produção. As respostas são
fixtures sintéticas; esta verificação não substitui testes de autorização da API.
"""
from __future__ import annotations

import argparse
import asyncio
from contextlib import asynccontextmanager
from dataclasses import dataclass, field
import json
import re
import time
from urllib.parse import parse_qs, urlparse

from playwright.async_api import async_playwright, expect

TOKEN_A = "qa-busca-sessao-a"
TOKEN_B = "qa-busca-sessao-b"
ID_A = "a1b2c3d4-1111-4111-8111-111111111111"
ID_A2 = "e5f60718-2222-4222-8222-222222222222"
ID_B = "b0b0b0b0-3333-4333-8333-333333333333"
AMBIG_A = "c0ffee00-1111-4111-8111-111111111111"
AMBIG_B = "c0ffee00-2222-4222-8222-222222222222"
USERS = {
    TOKEN_A: {"id": 101, "nome": "Ana Teste", "email": "ana@example.test", "cpf": "00000000191", "dataNascimento": "1990-01-15", "telefone": None},
    TOKEN_B: {"id": 202, "nome": "Bruno Teste", "email": "bruno@example.test", "cpf": "00000000272", "dataNascimento": "1991-02-20", "telefone": None},
}
INIT_SCRIPT = """
if (!sessionStorage.getItem('qa.busca.inicializada')) {
  sessionStorage.setItem('qa.busca.inicializada', 'true');
  sessionStorage.setItem('razao.auth.token', 'qa-busca-sessao-a');
}
"""


def loan(number, token=TOKEN_A):
    user = USERS[token]
    return {
        "numeroSolicitacao": number, "clienteId": user["id"], "clienteNome": user["nome"],
        "bemId": user["id"], "bemDescricao": "Bem sintético de " + user["nome"],
        "valorBem": 35000, "valorEntrada": 10000, "valorFinanciado": 25000,
        "prazoMeses": 12, "taxaJurosMensal": 1.5, "valorParcela": 2292,
        "valorTotalPago": 27504, "saldoDevedor": 0, "status": "EM_ANALISE",
        "dataSolicitacao": "2026-11-01", "dataAnalise": None, "motivoReprovacao": None,
        "sistemaAmortizacao": "PRICE", "totalParcelasPendentes": 0,
        "parcelasPagas": 0, "parcelasPendentes": 0, "parcelasAtrasadas": 0,
        "versao": 0, "taxaAnualEfetiva": 19.5618,
    }


@dataclass
class Deferred:
    token: str
    status: int = 200
    body: object | None = None
    started: asyncio.Event = field(default_factory=asyncio.Event)
    released: asyncio.Event = field(default_factory=asyncio.Event)
    finished: asyncio.Event = field(default_factory=asyncio.Event)


class FakeAPI:
    def __init__(self, base_url):
        self.origin = self.get_origin(base_url)
        self.requests = []
        self.list_data = {TOKEN_A: [loan(ID_A), loan(ID_A2)], TOKEN_B: [loan(ID_B, TOKEN_B)]}
        self.deferred = []
        self.unexpected = []
        self.closing = False

    @staticmethod
    def get_origin(url):
        u = urlparse(url)
        return f"{u.scheme}://{u.netloc}"

    def hold_next(self, token=TOKEN_A, status=200, body=None):
        item = Deferred(token, status, body)
        self.deferred.append(item)
        return item

    def count(self, path="/api/financiamentos", token=None):
        return sum(r[1] == path and (token is None or r[2] == token) for r in self.requests)

    async def handle(self, route):
        request = route.request
        parsed = urlparse(request.url)
        path = parsed.path.rstrip("/")
        if not path.startswith("/api/"):
            if self.get_origin(request.url) != self.origin:
                self.unexpected.append("Requisição externa bloqueada: " + request.url)
                await route.abort()
            else:
                await route.continue_()
            return
        # Mesmo uma configuração incorreta nunca permite que a API real seja acessada.
        if self.get_origin(request.url) != self.origin:
            self.unexpected.append("A interface não está usando /api na mesma origem: " + request.url)
        token = request.headers.get("authorization", "").removeprefix("Bearer ")
        self.requests.append((request.method, path, token))
        headers = {"Access-Control-Allow-Origin": "*", "Access-Control-Allow-Headers": "Content-Type, Authorization", "Access-Control-Allow-Methods": "GET, POST, PUT, OPTIONS"}
        if request.method == "OPTIONS":
            await route.fulfill(status=204, headers=headers)
            return
        user = USERS.get(token)
        status = 200
        body = None
        if path == "/api/auth/login" and request.method == "POST":
            data = request.post_data_json
            login_token = TOKEN_B if data.get("email") == USERS[TOKEN_B]["email"] else TOKEN_A
            body = {"token": login_token, "usuario": USERS[login_token]}
        elif path == "/api/auth/logout":
            status = 204
        elif user is None:
            status, body = 401, {"messages": ["Sessão de teste ausente."]}
        elif path == "/api/auth/me":
            body = user
        elif path == "/api/clientes/me":
            body = {**user, "renda": 50000, "scoreCredito": 650}
        elif path == "/api/clientes":
            body = [{**user, "renda": 50000, "scoreCredito": 650}]
        elif path == "/api/bens":
            body = []
        elif path == "/api/financiamentos":
            body = list(self.list_data[token])
            pending = next((d for d in self.deferred if d.token == token and not d.started.is_set()), None)
            if pending:
                pending.started.set()
                await pending.released.wait()
                status = pending.status
                body = pending.body if pending.body is not None else body
                try:
                    if status == 204:
                        await route.fulfill(status=status, headers=headers)
                    else:
                        await route.fulfill(status=status, json=body, headers=headers)
                except Exception:
                    if not self.closing:
                        raise
                finally:
                    pending.finished.set()
                return
        elif path.startswith("/api/financiamentos/"):
            suffix = path[len("/api/financiamentos/"):]
            number = suffix.split("/")[0]
            owned = next((f for f in self.list_data[token] if f["numeroSolicitacao"].lower() == number.lower()), None)
            if owned is None:
                status, body = 404, {"messages": ["Solicitação inexistente na fixture do titular."]}
            elif suffix.endswith("/parcelas") or suffix.endswith("/amortizacoes"):
                body = []
            elif "/" not in suffix:
                body = owned
            else:
                self.unexpected.append("Endpoint financeiro fora do escopo: " + path)
                status, body = 404, {"messages": ["Endpoint não simulado."]}
        else:
            self.unexpected.append("Endpoint não previsto: " + path)
            status, body = 404, {"messages": ["Endpoint não simulado."]}
        if status == 204:
            await route.fulfill(status=status, headers=headers)
        else:
            await route.fulfill(status=status, json=body, headers=headers)

    async def close(self):
        self.closing = True
        pending = [d for d in self.deferred if d.started.is_set() and not d.finished.is_set()]
        for item in pending:
            item.released.set()
        if pending:
            await asyncio.gather(*(asyncio.wait_for(d.finished.wait(), 3) for d in pending), return_exceptions=True)


async def frames(page):
    await page.evaluate("() => new Promise(resolve => requestAnimationFrame(() => requestAnimationFrame(resolve)))")


async def release(page, pending):
    pending.released.set()
    await asyncio.wait_for(pending.finished.wait(), 5)
    # A entrega HTTP e a atualização React têm ciclos distintos.
    await page.wait_for_timeout(80)
    await frames(page)


def search_input(page):
    return page.get_by_label("Número da solicitação", exact=True)


def search_form(page):
    return search_input(page).locator("xpath=ancestor::form")


def search_alert(page):
    return page.locator("[role='alert']").filter(has_text=re.compile("código|número|solicita|consultar", re.I))


async def submit(page, value, enter=False):
    await search_input(page).fill(value)
    if enter:
        await search_input(page).press("Enter")
    else:
        await search_form(page).get_by_role("button", name="Ir", exact=True).click()


async def detail_is(page, number):
    await expect(page).to_have_url(re.compile(r"/financiamentos/detalhe/?\?id=" + re.escape(number) + r"$"))
    assert parse_qs(urlparse(page.url).query).get("id") == [number], page.url
    await expect(page.get_by_role("heading", name="Solicitação " + number[:8].upper(), exact=True)).to_be_visible()


async def stay_on(page, path):
    await frames(page)
    assert urlparse(page.url).path.rstrip("/") == path.rstrip("/"), page.url


@asynccontextmanager
async def scenario(browser, base_url, width=1280):
    context = await browser.new_context(viewport={"width": width, "height": 900}, locale="pt-BR", service_workers="block")
    await context.add_init_script(INIT_SCRIPT)
    api = FakeAPI(base_url)
    await context.route("**/*", api.handle)
    page = await context.new_page()
    page.set_default_timeout(8000)
    errors = []
    page.on("pageerror", lambda error: errors.append(str(error)))
    try:
        await page.goto(base_url + "/clientes/", wait_until="networkidle")
        await expect(search_input(page)).to_be_visible()
        await expect(page.get_by_role("heading", name="Cliente", exact=True)).to_be_visible()
        yield page, api
        assert not errors, errors
        assert not api.unexpected, api.unexpected
    finally:
        await api.close()
        await context.close()


async def code_short(browser, base):
    async with scenario(browser, base) as (page, api):
        await submit(page, "  A1b2C3d4  ")
        await detail_is(page, ID_A)
        assert api.count() == 1


async def code_full(browser, base):
    async with scenario(browser, base) as (page, api):
        await submit(page, "  " + ID_A2.upper() + "  ", enter=True)
        await detail_is(page, ID_A2)
        assert api.count() == 1


async def invalid_no_get(browser, base):
    async with scenario(browser, base) as (page, api):
        for value in ["", "a1b2c3d", "a1b2c3d45", "zzzzzzzz", ID_A.replace("-", ""), ID_A.replace("-", "_", 1)]:
            await submit(page, value, enter=True)
            await expect(search_alert(page)).to_be_visible()
            await expect(search_input(page)).to_have_attribute("aria-invalid", "true")
            await stay_on(page, "/clientes/")
        assert api.count() == 0, api.requests


async def not_found(browser, base):
    async with scenario(browser, base) as (page, api):
        for value in ["deadbeef", ID_B.upper()]:
            await submit(page, value)
            await expect(search_alert(page)).to_contain_text(re.compile("não.*(encontr|localiz)", re.I))
            await stay_on(page, "/clientes/")
        assert api.count() == 2
        assert api.count("/api/financiamentos/" + ID_B) == 0


async def ambiguous(browser, base):
    async with scenario(browser, base) as (page, api):
        api.list_data[TOKEN_A] = [loan(AMBIG_A), loan(AMBIG_B)]
        await submit(page, "c0FfEe00")
        await expect(search_alert(page)).to_contain_text(re.compile("mais de uma|ambígu", re.I))
        await stay_on(page, "/clientes/")
        assert api.count() == 1
        assert not any(r[1].startswith("/api/financiamentos/") for r in api.requests)
        # O identificador completo resolve a ambiguidade sem escolher a primeira linha.
        await submit(page, AMBIG_B.upper())
        await detail_is(page, AMBIG_B)


async def pending_double(browser, base):
    async with scenario(browser, base) as (page, api):
        pending = api.hold_next()
        await submit(page, ID_A[:8], enter=True)
        await asyncio.wait_for(pending.started.wait(), 5)
        await expect(search_form(page)).to_have_attribute("aria-busy", "true")
        await expect(search_form(page).get_by_role("button", name="Buscando…", exact=True)).to_be_disabled()
        await search_input(page).press("Enter")
        await search_form(page).evaluate("form => { form.requestSubmit(); form.requestSubmit(); }")
        await frames(page)
        assert api.count() == 1, api.requests
        await release(page, pending)
        await detail_is(page, ID_A)


async def edit_pending(browser, base):
    async with scenario(browser, base) as (page, api):
        old = api.hold_next()
        await submit(page, ID_A[:8])
        await asyncio.wait_for(old.started.wait(), 5)
        new = api.hold_next()
        await submit(page, ID_A2[:8], enter=True)
        await asyncio.wait_for(new.started.wait(), 5)
        assert api.count() == 2
        await release(page, old)
        await stay_on(page, "/clientes/")
        await expect(search_form(page)).to_have_attribute("aria-busy", "true")
        await expect(search_form(page).get_by_role("button", name="Buscando…", exact=True)).to_be_disabled()
        await expect(search_alert(page)).to_have_count(0)
        await release(page, new)
        await detail_is(page, ID_A2)


async def edit_without_new_submit(browser, base):
    async with scenario(browser, base) as (page, api):
        pending = api.hold_next()
        await submit(page, ID_A[:8])
        await asyncio.wait_for(pending.started.wait(), 5)
        await search_input(page).fill("deadbeef")
        await release(page, pending)
        await stay_on(page, "/clientes/")
        await expect(search_input(page)).to_have_value("deadbeef")
        await expect(search_form(page).get_by_role("button", name="Ir", exact=True)).to_be_enabled()
        await expect(search_alert(page)).to_have_count(0)


async def navigation_pending(browser, base):
    async with scenario(browser, base) as (page, api):
        pending = api.hold_next()
        await submit(page, ID_A[:8])
        await asyncio.wait_for(pending.started.wait(), 5)
        await page.get_by_role("link", name="Bens", exact=True).click()
        await expect(page).to_have_url(re.compile(r"/bens/?$"))
        await release(page, pending)
        await stay_on(page, "/bens/")
        await expect(search_form(page).get_by_role("button", name="Ir", exact=True)).to_be_enabled()
        await expect(search_alert(page)).to_have_count(0)


async def switch_session(browser, base, status):
    async with scenario(browser, base) as (page, api):
        old = api.hold_next(status=status, body=([loan(ID_A)] if status == 200 else {"messages": ["Sessão A expirada."]}))
        await submit(page, ID_A[:8])
        await asyncio.wait_for(old.started.wait(), 5)
        await page.get_by_role("button", name="Sair", exact=True).click()
        await expect(page.get_by_role("heading", name="Entre na sua conta", exact=True)).to_be_visible()
        await page.locator('input[autocomplete="username"]').fill(USERS[TOKEN_B]["email"])
        await page.locator('input[autocomplete="current-password"]').fill("SenhaTeste2026")
        await page.get_by_role("button", name="Entrar", exact=True).click()
        await expect(page.get_by_role("heading", name="Visão geral", exact=True)).to_be_visible()
        await expect(search_input(page)).to_be_visible()
        await release(page, old)
        await stay_on(page, "/")
        assert await page.evaluate("sessionStorage.getItem('razao.auth.token')") == TOKEN_B
        await expect(search_input(page)).to_have_value("")
        await expect(search_alert(page)).to_have_count(0)
        await submit(page, ID_B[:8], enter=True)
        await detail_is(page, ID_B)


async def session_old_200(browser, base):
    await switch_session(browser, base, 200)


async def session_old_401(browser, base):
    await switch_session(browser, base, 401)


async def server_error(browser, base):
    async with scenario(browser, base) as (page, api):
        pending = api.hold_next(status=503, body={"messages": ["Indisponibilidade sintética."]})
        await submit(page, ID_A[:8])
        await asyncio.wait_for(pending.started.wait(), 5)
        await release(page, pending)
        await expect(search_alert(page)).to_contain_text(re.compile("não foi possível|tente novamente", re.I))
        await stay_on(page, "/clientes/")
        await expect(search_form(page).get_by_role("button", name="Ir", exact=True)).to_be_enabled()


async def mobile_feedback(browser, base):
    for width in [320, 360]:
        async with scenario(browser, base, width=width) as (page, api):
            await submit(page, "não é um número", enter=True)
            alert = search_alert(page)
            await expect(alert).to_be_visible()
            sizes = await page.evaluate("({viewport: innerWidth, content: document.documentElement.scrollWidth})")
            assert sizes["content"] <= sizes["viewport"] + 1, (width, sizes)
            for element in [search_input(page), search_form(page), alert]:
                box = await element.bounding_box()
                assert box and box["x"] >= -1 and box["x"] + box["width"] <= width + 1, (width, box)
            described = await search_input(page).get_attribute("aria-describedby")
            alert_id = await alert.get_attribute("id")
            assert alert_id and alert_id in described.split(), (alert_id, described)
            assert api.count() == 0


CASES = [
    ("curto_trim_case", code_short),
    ("completo_trim_enter", code_full),
    ("invalido_sem_get", invalid_no_get),
    ("ausente_uuid_outra_conta", not_found),
    ("prefixo_ambiguo", ambiguous),
    ("loading_submit_duplicado", pending_double),
    ("edicao_e_reconsulta_pendentes", edit_pending),
    ("edicao_descarta_resposta", edit_without_new_submit),
    ("navegacao_descarta_resposta", navigation_pending),
    ("sessao_A_B_resposta_200", session_old_200),
    ("sessao_A_B_resposta_401", session_old_401),
    ("falha_api_feedback", server_error),
    ("mobile_320_360_feedback", mobile_feedback),
]


async def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-url", default="http://127.0.0.1:3090")
    parser.add_argument("--browser", default="/usr/bin/chromium")
    parser.add_argument("--case", action="append", default=[], help="Executa somente casos cujo nome contenha este texto; pode repetir.")
    args = parser.parse_args()
    base = args.base_url.rstrip("/")
    host = urlparse(base).hostname
    if host not in {"127.0.0.1", "localhost", "::1"}:
        parser.error("Use um frontend estático local; o roteiro não é destinado à produção.")
    selected = [(name, fn) for name, fn in CASES if not args.case or any(part.lower() in name.lower() for part in args.case)]
    if not selected:
        parser.error("Nenhum caso corresponde ao filtro.")
    async with async_playwright() as pw:
        browser = await pw.chromium.launch(executable_path=args.browser, headless=True, args=["--no-sandbox"])
        try:
            for name, fn in selected:
                started = time.perf_counter()
                await fn(browser, base)
                print(f"OK {name} ({time.perf_counter()-started:.2f}s)", flush=True)
        finally:
            await browser.close()
    print(json.dumps({"resultado": "aprovado", "casos": len(selected), "api": "interceptada", "producao_acessada": False}, ensure_ascii=False))


if __name__ == "__main__":
    asyncio.run(main())
