import type { StatusFinanciamento, StatusParcela } from "./types";

const currencyFormatter = new Intl.NumberFormat("pt-BR", {
  style: "currency",
  currency: "BRL",
});

const dateFormatter = new Intl.DateTimeFormat("pt-BR", { timeZone: "UTC" });

export function formatMoney(value: number | string): string {
  const n = typeof value === "string" ? Number(value) : value;
  return currencyFormatter.format(Number.isFinite(n) ? n : 0);
}

export function formatDate(value: string | null): string {
  if (!value) return "—";
  return dateFormatter.format(new Date(`${value}T00:00:00`));
}

export function formatShortId(uuid: string): string {
  return uuid.slice(0, 8).toUpperCase();
}

export const statusFinanciamentoLabel: Record<StatusFinanciamento, string> = {
  EM_ANALISE: "Em análise",
  APROVADO: "Aprovado",
  REPROVADO: "Reprovado",
  QUITADO: "Quitado",
};

export const statusFinanciamentoTone: Record<StatusFinanciamento, "neutral" | "success" | "maroon" | "amber"> = {
  EM_ANALISE: "amber",
  APROVADO: "success",
  REPROVADO: "maroon",
  QUITADO: "success",
};

export const statusParcelaLabel: Record<StatusParcela, string> = {
  PENDENTE: "Pendente",
  PAGA: "Paga",
  ATRASADA: "Atrasada",
};

export const statusParcelaTone: Record<StatusParcela, "neutral" | "success" | "amber"> = {
  PENDENTE: "neutral",
  PAGA: "success",
  ATRASADA: "amber",
};
