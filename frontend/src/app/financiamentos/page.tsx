"use client";

import Link from "next/link";
import { useState } from "react";
import { listarFinanciamentos } from "@/lib/api";
import { useAsync } from "@/lib/useAsync";
import { formatDate, formatMoney, formatShortId, statusFinanciamentoLabel, statusFinanciamentoTone } from "@/lib/format";
import { PageHeader, Select } from "@/components/ui";
import { Notice } from "@/components/Notice";
import { StatusPill } from "@/components/StatusPill";
import { StatusPagamentos } from "@/components/StatusPagamentos";
import { situacaoPagamentos } from "@/lib/pagamentos";

export default function FinanciamentosPage() {
  const { data, error, loading } = useAsync(listarFinanciamentos);
  const [filtro, setFiltro] = useState("TODOS");
  const financiam = (data ?? []).filter((item) => {
    if (filtro === "TODOS") return true;
    if (["EM_ATRASO", "PARCIALMENTE_PAGO", "EM_DIA"].includes(filtro)) return situacaoPagamentos(item) === filtro;
    return item.status === filtro;
  });

  return (
    <div>
      <PageHeader
        eyebrow="Bradesco"
        title="Financiamentos"
        description="Acompanhe a aprovação dos contratos e a situação dos pagamentos de cada financiamento."
        action={<Link href="/simulacao" className="rounded-full bg-brand px-5 py-2.5 text-sm font-semibold text-white">Nova solicitação</Link>}
      />
      <div className="mb-5 max-w-56">
        <label htmlFor="filtro" className="mb-1.5 block text-sm text-ink-muted">Filtrar por situação</label>
        <Select id="filtro" value={filtro} onChange={(e) => setFiltro(e.target.value)}>
          <option value="TODOS">Todas</option>
          <optgroup label="Contrato">
            <option value="EM_ANALISE">Em análise</option>
            <option value="APROVADO">Aprovados</option>
            <option value="REPROVADO">Reprovados</option>
            <option value="QUITADO">Quitados</option>
          </optgroup>
          <optgroup label="Pagamentos">
            <option value="EM_ATRASO">Em atraso</option>
            <option value="PARCIALMENTE_PAGO">Parcialmente pagos</option>
            <option value="EM_DIA">Em dia</option>
          </optgroup>
        </Select>
      </div>
      {error && <div className="mb-4"><Notice>{error}</Notice></div>}
      <div className="overflow-x-auto rounded-xl border border-hairline bg-surface">
        <table className="w-full text-left text-sm">
          <thead className="border-b border-hairline text-ink-muted">
            <tr>
              <th className="px-4 py-3 font-medium">Solicitação</th>
              <th className="px-4 py-3 font-medium">Cliente / Bem</th>
              <th className="px-4 py-3 font-medium">Data</th>
              <th className="px-4 py-3 text-right font-medium">Parcela</th>
              <th className="px-4 py-3 text-right font-medium">Saldo devedor</th>
              <th className="px-4 py-3 font-medium">Contrato</th>
              <th className="px-4 py-3 font-medium">Pagamentos</th>
            </tr>
          </thead>
          <tbody>
            {loading && <tr><td colSpan={7} className="px-4 py-6 text-ink-muted">Carregando…</td></tr>}
            {!loading && financiam.length === 0 && <tr><td colSpan={7} className="px-4 py-6 text-ink-muted">Nenhum financiamento para este filtro.</td></tr>}
            {financiam.map((item) => (
              <tr key={item.numeroSolicitacao} className="border-b border-hairline last:border-0">
                <td className="px-4 py-3 font-mono">
                  <Link className="text-accent hover:underline" href={`/financiamentos/detalhe?id=${encodeURIComponent(item.numeroSolicitacao)}`}>{formatShortId(item.numeroSolicitacao)}</Link>
                </td>
                <td className="px-4 py-3"><strong className="font-medium">{item.clienteNome}</strong><div className="text-xs text-ink-muted">{item.bemDescricao ?? "Bem sem descrição"}</div></td>
                <td className="px-4 py-3 text-ink-muted">{formatDate(item.dataSolicitacao)}</td>
                <td className="px-4 py-3 text-right font-mono">{formatMoney(item.valorParcela)}</td>
                <td className="px-4 py-3 text-right font-mono">{formatMoney(item.saldoDevedor)}</td>
                <td className="px-4 py-3"><StatusPill label={statusFinanciamentoLabel[item.status]} tone={statusFinanciamentoTone[item.status]} /></td>
                <td className="px-4 py-3"><StatusPagamentos financiamento={item} /></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
