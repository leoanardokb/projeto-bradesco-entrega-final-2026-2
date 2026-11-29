"use client";

import Link from "next/link";
import { useRouter, usePathname } from "next/navigation";
import { FormEvent, useEffect, useId, useRef, useState } from "react";
import { useAuth } from "@/components/AuthProvider";
import { BrandLogo, ThemeToggle } from "@/components/ThemeToggle";
import { listarFinanciamentos, obterTokenLocal } from "@/lib/api";
import { identificadorSolicitacaoValido, resolverSolicitacao } from "@/lib/buscaSolicitacao";

const links = [
  { href: "/", label: "Visão geral" },
  { href: "/clientes", label: "Cliente" },
  { href: "/bens", label: "Bens" },
  { href: "/simulacao", label: "Simulação" },
  { href: "/financiamentos", label: "Financiamentos" },
];

export function TopBar() {
  const pathname = usePathname();
  const router = useRouter();
  const { usuario, sair } = useAuth();
  const rotaPublica = pathname === "/login" || pathname === "/login/" || pathname === "/cadastro" || pathname === "/cadastro/";
  const [numero, setNumero] = useState("");
  const [erroNumero, setErroNumero] = useState("");
  const [buscando, setBuscando] = useState(false);
  const inputId = useId();
  const ajudaId = `${inputId}-ajuda`;
  const erroId = `${inputId}-erro`;
  const montado = useRef(false);
  const versaoBusca = useRef(0);
  const buscaPendente = useRef(false);
  const contextoAtual = useRef({ usuarioId: usuario?.id, pathname });
  contextoAtual.current = { usuarioId: usuario?.id, pathname };

  function invalidarBusca() {
    versaoBusca.current++;
    buscaPendente.current = false;
    setBuscando(false);
    setErroNumero("");
  }

  useEffect(() => {
    montado.current = true;
    function expirou() { invalidarBusca(); setNumero(""); }
    window.addEventListener("razao:auth-expired", expirou);
    return () => {
      montado.current = false;
      versaoBusca.current++;
      buscaPendente.current = false;
      window.removeEventListener("razao:auth-expired", expirou);
    };
  }, []);

  useEffect(() => { invalidarBusca(); setNumero(""); }, [usuario?.id]);
  useEffect(() => { invalidarBusca(); }, [pathname]);

  async function irParaSolicitacao(e: FormEvent) {
    e.preventDefault();
    if (buscaPendente.current) return;
    const id = numero.trim();
    if (!identificadorSolicitacaoValido(id)) {
      setErroNumero("Informe o código de 8 caracteres mostrado na lista ou o número completo.");
      return;
    }
    const token = obterTokenLocal();
    const usuarioId = usuario?.id;
    if (!token || usuarioId == null) return;
    const versao = ++versaoBusca.current;
    const aindaAtual = () => montado.current && versao === versaoBusca.current &&
      token === obterTokenLocal() && contextoAtual.current.usuarioId === usuarioId &&
      contextoAtual.current.pathname === pathname;
    buscaPendente.current = true;
    setBuscando(true);
    setErroNumero("");
    try {
      const solicitacoes = await listarFinanciamentos();
      if (!aindaAtual()) return;
      const resultado = resolverSolicitacao(id, solicitacoes);
      if (resultado.status === "encontrada") {
        router.push(`/financiamentos/detalhe?id=${encodeURIComponent(resultado.numeroSolicitacao)}`);
      } else if (resultado.status === "ambigua") {
        setErroNumero("Esse código identifica mais de uma solicitação na sua conta. Abra a desejada na lista de financiamentos ou informe o número completo.");
      } else {
        setErroNumero("Não encontramos essa solicitação na sua conta. Confira o código na lista de financiamentos.");
      }
    } catch {
      if (aindaAtual()) setErroNumero("Não foi possível consultar suas solicitações agora. Tente novamente.");
    } finally {
      if (montado.current && versao === versaoBusca.current) {
        buscaPendente.current = false;
        setBuscando(false);
      }
    }
  }

  if (rotaPublica) return (
    <header className="border-b border-hairline bg-paper">
      <div className="mx-auto flex max-w-content items-center justify-between gap-3 px-6 py-5 sm:px-10">
        <Link href="/login/" aria-label="Bradesco — início" className="inline-flex items-center">
          <BrandLogo />
        </Link>
        <ThemeToggle />
      </div>
    </header>
  );
  if (!usuario) return null;

  return (
    <div className="sticky top-0 z-20">
      {/* Barra utilitária */}
      <div className="bg-brand text-white">
        <div className="mx-auto max-w-content px-6 py-2 text-sm sm:px-10">
          <div className="flex min-w-0 flex-col gap-2 sm:flex-row sm:items-end sm:justify-between sm:gap-4">
          <form onSubmit={irParaSolicitacao} aria-busy={buscando} className="w-full min-w-0 sm:max-w-lg">
            <label htmlFor={inputId} className="mb-1 block text-xs font-medium text-white">Número da solicitação</label>
            <div className="flex min-w-0 items-center gap-2">
            <input
              id={inputId}
              value={numero}
              maxLength={64}
              aria-invalid={Boolean(erroNumero)}
              aria-describedby={erroNumero ? `${ajudaId} ${erroId}` : ajudaId}
              autoComplete="off"
              spellCheck={false}
              onChange={(e) => { setNumero(e.target.value); invalidarBusca(); }}
              placeholder="Código da lista ou número completo"
              className="min-w-0 flex-1 rounded-full border border-white/40 bg-white/10 px-3 py-1 text-xs text-white placeholder:text-white outline-none focus:border-white"
            />
            <button
              type="submit"
              disabled={buscando}
              className="shrink-0 rounded-full bg-surface px-3 py-1 text-xs font-semibold text-ink hover:bg-paper-soft disabled:cursor-wait disabled:opacity-70"
            >
              {buscando ? "Buscando…" : "Ir"}
            </button>
            </div>
            <p id={ajudaId} className="mt-1 text-xs text-white">Use os 8 caracteres mostrados na lista ou o número completo.</p>
          </form>
          <a href="mailto:suporte@razao.app" className="self-end whitespace-nowrap text-white hover:underline sm:pb-5">
            Central de ajuda
          </a>
          </div>
          {erroNumero && <p id={erroId} role="alert" className="mt-2 break-words text-xs text-white">{erroNumero}</p>}
        </div>
      </div>

      {/* Header principal */}
      <header className="border-b border-hairline bg-paper">
        <div className="mx-auto flex max-w-content items-center justify-between gap-4 px-6 py-4 sm:px-10">
          <Link href="/" aria-label="Bradesco — início" className="inline-flex shrink-0 items-center py-1">
            <BrandLogo />
          </Link>

          <nav className="hidden items-center gap-1 md:flex">
            {links.map((link) => {
              const active = link.href === "/" ? pathname === "/" : pathname.startsWith(link.href);
              return (
                <Link
                  key={link.href}
                  href={link.href}
                  className={`rounded-full px-4 py-2 text-sm font-medium transition-colors ${
                    active ? "bg-brand-soft text-accent" : "text-ink-muted hover:bg-ink/[0.05] hover:text-ink"
                  }`}
                >
                  {link.label}
                </Link>
              );
            })}
          </nav>

          <div className="flex items-center gap-2">
            <ThemeToggle />
            <span className="hidden max-w-32 truncate text-sm text-ink-muted lg:inline" title={usuario.nome}>{usuario.nome.split(" ")[0]}</span>
            <button type="button" onClick={() => void sair()} className="rounded-full border border-hairline px-4 py-2.5 text-sm font-semibold text-ink hover:border-brand hover:text-accent">Sair</button>
          </div>
        </div>
        <nav className="flex gap-1 overflow-x-auto border-t border-hairline px-4 py-2 md:hidden" aria-label="Menu principal celular">
          {links.map(link=><Link key={link.href} href={link.href} className="shrink-0 rounded-full px-3 py-2 text-sm text-ink-muted hover:bg-brand-soft">{link.label}</Link>)}
        </nav>
      </header>
    </div>
  );
}
