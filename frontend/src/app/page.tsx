"use client";

import Link from "next/link";
import { listarBens, listarFinanciamentos } from "@/lib/api";
import { useAuth } from "@/components/AuthProvider";
import { useAsync } from "@/lib/useAsync";
import { Card, PageHeader } from "@/components/ui";
import { Notice } from "@/components/Notice";

export default function InicioPage() {
  const { usuario } = useAuth();
  const bens = useAsync(listarBens);
  const financiamentos = useAsync(listarFinanciamentos);
  const problemas = [bens.error, financiamentos.error].filter(Boolean);

  return (
    <div>
      <PageHeader
        eyebrow="Bradesco · Painel"
        title="Visão geral"
        description="Consulte seus dados, bens, simulações e financiamentos registrados no sistema."
      />
      {problemas.length > 0 && <div className="mb-6"><Notice>Não foi possível consultar todos os dados. Verifique se a API Spring Boot está funcionando.</Notice></div>}
      <div className="mb-8 grid grid-cols-1 gap-4 sm:grid-cols-3">
        <Card><p className="text-sm text-ink-muted">Cliente</p><p className="mt-2 break-words text-xl font-semibold text-ink">{usuario?.nome}</p></Card>
        <Card><p className="text-sm text-ink-muted">Bens cadastrados</p><p className="mt-2 text-3xl font-semibold text-ink">{bens.loading ? "…" : (bens.data?.length ?? "—")}</p></Card>
        <Card><p className="text-sm text-ink-muted">Financiamentos</p><p className="mt-2 text-3xl font-semibold text-ink">{financiamentos.loading ? "…" : (financiamentos.data?.length ?? "—")}</p></Card>
      </div>
      <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
        <Link href="/clientes" className="block rounded-xl border border-hairline p-6 hover:border-brand"><h2 className="font-semibold text-lg">Cliente</h2><p className="mt-2 text-sm text-ink-muted">Consulte os dados da sua conta e informe sua renda mensal.</p></Link>
        <Link href="/bens" className="block rounded-xl border border-hairline p-6 hover:border-brand"><h2 className="font-semibold text-lg">Cadastro de bens</h2><p className="mt-2 text-sm text-ink-muted">Registre veículos, imóveis e outros bens para financiamento.</p></Link>
        <Link href="/simulacao" className="block rounded-xl border border-hairline p-6 hover:border-brand"><h2 className="font-semibold text-lg">Simular e solicitar</h2><p className="mt-2 text-sm text-ink-muted">Calcule condições e envie uma proposta para análise automática.</p></Link>
        <Link href="/financiamentos" className="block rounded-xl border border-hairline p-6 hover:border-brand"><h2 className="font-semibold text-lg">Consultar financiamentos</h2><p className="mt-2 text-sm text-ink-muted">Acompanhe aprovações, contratos, parcelas e pagamentos.</p></Link>
      </div>
      <p className="mt-8 text-xs text-ink-muted">Seu acesso é autenticado. Os dados do cliente são vinculados à sua conta.</p>
    </div>
  );
}
