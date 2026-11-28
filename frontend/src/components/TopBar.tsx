"use client";

import Link from "next/link";
import { useRouter, usePathname } from "next/navigation";
import { FormEvent, useState } from "react";
import { useAuth } from "@/components/AuthProvider";
import { BrandLogo, ThemeToggle } from "@/components/ThemeToggle";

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

  function irParaSolicitacao(e: FormEvent) {
    e.preventDefault();
    const id = numero.trim();
    if (!/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(id)) {
      setErroNumero("Informe o número completo da solicitação (UUID com 36 caracteres).");
      return;
    }
    setErroNumero("");
    router.push(`/financiamentos/detalhe?id=${encodeURIComponent(id)}`);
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
        <div className="mx-auto flex max-w-content items-center justify-between gap-4 px-6 py-2 sm:px-10 text-sm">
          <form onSubmit={irParaSolicitacao} className="flex items-center gap-2">
            <span className="hidden text-white sm:inline">Ir para solicitação</span>
            <input
              value={numero}
              maxLength={36}
              aria-label="Número da solicitação"
              onChange={(e) => { setNumero(e.target.value); setErroNumero(""); }}
              placeholder="nº da solicitação"
              className="w-40 rounded-full border border-white/40 bg-white/10 px-3 py-1 text-xs text-white placeholder:text-white outline-none focus:border-white sm:w-52"
            />
            <button
              type="submit"
              className="rounded-full bg-surface px-3 py-1 text-xs font-semibold text-ink hover:bg-paper-soft"
            >
              Ir
            </button>
          </form>
          {erroNumero && <span role="alert" className="text-xs text-white">{erroNumero}</span>}
          <a href="mailto:suporte@razao.app" className="text-white hover:underline">
            Central de ajuda
          </a>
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
