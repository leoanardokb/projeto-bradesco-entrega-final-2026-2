"use client";

import Link from "next/link";
import { FormEvent, useEffect, useState } from "react";
import { useAuth } from "@/components/AuthProvider";
import { Button, Card, Field, TextInput } from "@/components/ui";
import { Notice } from "@/components/Notice";
import { ApiError } from "@/lib/api";
import { validarLoginConta } from "@/lib/validation";

export default function LoginPage() {
  const { entrar } = useAuth();
  const [email, setEmail] = useState("");
  const [senha, setSenha] = useState("");
  const [mostraSenha, setMostraSenha] = useState(false);
  const [enviando, setEnviando] = useState(false);
  const [erro, setErro] = useState("");
  const [criado, setCriado] = useState(false);

  useEffect(() => { setCriado(new URLSearchParams(window.location.search).get("cadastro") === "sucesso"); }, []);

  async function enviar(e: FormEvent) {
    e.preventDefault();
    const erros = validarLoginConta(email, senha);
    if (erros.length) { setErro(erros.join(" ")); return; }
    setErro("");
    setEnviando(true);
    try {
      await entrar(email.trim(), senha);
    } catch (e) {
      setErro(e instanceof ApiError ? e.messages.join(" ") : "Não foi possível entrar. Tente novamente.");
    } finally { setEnviando(false); }
  }

  return (
    <div className="mx-auto w-full max-w-md py-4 sm:py-10">
      <Card className="p-7 shadow-2xl shadow-black/20 sm:p-10">
        <p className="text-sm font-semibold text-accent">Bem-vindo de volta</p>
        <h1 className="mt-2 font-display text-3xl font-semibold text-ink">Entre na sua conta</h1>
        <p className="mb-8 mt-2 text-sm text-ink-muted">Use o e-mail e a senha cadastrados.</p>
        {criado && <div className="mb-5 rounded-lg border border-success/20 bg-success-soft p-3 text-sm text-success" role="status">Conta criada com sucesso! Agora entre com seus dados.</div>}
        <form onSubmit={enviar} className="space-y-5">
          <Field label="E-mail">
            <TextInput required type="email" autoComplete="username" maxLength={254} placeholder="voce@exemplo.com" value={email} onChange={(e) => setEmail(e.target.value)} />
          </Field>
          <Field label="Senha">
            <div className="relative">
              <TextInput required type={mostraSenha ? "text" : "password"} autoComplete="current-password" placeholder="Digite sua senha" value={senha} onChange={(e) => setSenha(e.target.value)} className="w-full rounded-md border border-hairline bg-surface px-3 py-2 pr-20 text-sm text-ink outline-none focus:border-brand" />
              <button type="button" className="absolute inset-y-0 right-3 text-xs font-medium text-accent" onClick={() => setMostraSenha(!mostraSenha)} aria-label={mostraSenha ? "Ocultar senha" : "Mostrar senha"}>{mostraSenha ? "Ocultar" : "Mostrar"}</button>
            </div>
          </Field>
          {erro && <div role="alert"><Notice>{erro}</Notice></div>}
          <Button className="w-full" disabled={enviando} type="submit">{enviando ? "Verificando…" : "Entrar"}</Button>
        </form>
        <div className="mt-6 rounded-lg border border-hairline bg-paper p-4 text-sm">
          <h2 className="font-semibold text-ink">Conta de demonstração</h2>
          <p className="mt-2 text-xs text-ink-muted">Explore um único Honda Fit com financiamento aprovado e a primeira parcela vencida para testar os encargos por atraso e o boleto de demonstração. Este exemplo fictício fica somente nesta conta.</p>
          <p className="mt-2 text-xs text-ink-muted">Os pagamentos e as antecipações desta conta de demonstração são temporários: a cada novo login, os testes anteriores são descartados e o Honda Fit volta ao estado inicial, com a primeira parcela vencida há 10 dias. Atualizar a página ou navegar mantém os testes da sessão atual. Os dados das contas pessoais continuam salvos.</p>
          <dl className="mt-3 space-y-2 text-xs"><div><dt className="text-ink-muted">E-mail</dt><dd className="break-all font-mono">demonstracao@projeto.local</dd></div><div><dt className="text-ink-muted">Senha de demonstração</dt><dd className="break-all font-mono">DemoBradesco2026</dd></div></dl>
          <Button type="button" variant="secondary" className="mt-4 w-full" disabled={enviando} onClick={() => { setEmail("demonstracao@projeto.local"); setSenha("DemoBradesco2026"); setErro(""); }}>Preencher acesso de demonstração</Button>
        </div>
        <p className="mt-8 text-center text-sm text-ink-muted">Ainda não tem uma conta? <Link href="/cadastro/" className="font-semibold text-accent underline underline-offset-4 hover:text-ink">Crie uma aqui</Link></p>
      </Card>
    </div>
  );
}
