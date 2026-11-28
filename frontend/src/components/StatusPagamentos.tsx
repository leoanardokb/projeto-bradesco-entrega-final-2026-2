import { resumoPagamentos, type FinanciamentoPagamentos } from "@/lib/pagamentos";
import { StatusPill } from "./StatusPill";

export function StatusPagamentos({ financiamento, mostrarContagem = true }: {
  financiamento: FinanciamentoPagamentos;
  mostrarContagem?: boolean;
}) {
  const resumo = resumoPagamentos(financiamento);
  return <div className="space-y-1">
    <StatusPill label={resumo.label} tone={resumo.tone} />
    {mostrarContagem && <p className="text-xs text-ink-muted">{resumo.descricao}</p>}
  </div>;
}
