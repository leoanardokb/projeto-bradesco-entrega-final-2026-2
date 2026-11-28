import type { FinanciamentoResponse } from "./types";

export type SituacaoPagamentos = "EM_ATRASO" | "PARCIALMENTE_PAGO" | "EM_DIA" | "CONCLUIDOS" | "SEM_PARCELAS";
export type FinanciamentoPagamentos = Pick<FinanciamentoResponse, "status" | "parcelasPagas" | "parcelasPendentes" | "parcelasAtrasadas">;

export function situacaoPagamentos(f: FinanciamentoPagamentos): SituacaoPagamentos {
  if (f.status === "QUITADO") return "CONCLUIDOS";
  if (f.status !== "APROVADO") return "SEM_PARCELAS";
  if (f.parcelasAtrasadas > 0) return "EM_ATRASO";
  if (f.parcelasPagas > 0) return "PARCIALMENTE_PAGO";
  return "EM_DIA";
}

export function resumoPagamentos(f: FinanciamentoPagamentos): {
  situacao: SituacaoPagamentos;
  label: string;
  tone: "neutral" | "success" | "amber";
  descricao: string;
} {
  const situacao = situacaoPagamentos(f);
  switch (situacao) {
    case "EM_ATRASO":
      return { situacao, label: "Em atraso", tone: "amber", descricao: `${f.parcelasAtrasadas} ${f.parcelasAtrasadas === 1 ? "parcela em atraso" : "parcelas em atraso"} · ${f.parcelasPagas} ${f.parcelasPagas === 1 ? "paga" : "pagas"}` };
    case "PARCIALMENTE_PAGO":
      return { situacao, label: "Parcialmente pago", tone: "neutral", descricao: `${f.parcelasPagas} ${f.parcelasPagas === 1 ? "paga" : "pagas"} · ${f.parcelasPendentes} em aberto` };
    case "EM_DIA":
      return { situacao, label: "Em dia", tone: "success", descricao: `${f.parcelasPendentes} ${f.parcelasPendentes === 1 ? "parcela em aberto" : "parcelas em aberto"}` };
    case "CONCLUIDOS":
      return { situacao, label: "Concluídos", tone: "success", descricao: "Sem parcelas em aberto" };
    default:
      return { situacao, label: "Sem parcelas", tone: "neutral", descricao: "Nenhuma parcela gerada" };
  }
}
