import { formatShortId } from "./format";

const codigoCurto = /^[0-9a-f]{8}$/i;
const uuidCompleto = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

export type ResultadoBuscaSolicitacao =
  | { status: "encontrada"; numeroSolicitacao: string }
  | { status: "invalida" | "nao_encontrada" | "ambigua" };

export function identificadorSolicitacaoValido(entrada: string): boolean {
  const valor = entrada.trim();
  return codigoCurto.test(valor) || uuidCompleto.test(valor);
}

/** A lista recebida deve ser a retornada pela API do titular autenticado. */
export function resolverSolicitacao(
  entrada: string,
  solicitacoes: readonly { numeroSolicitacao: string }[],
): ResultadoBuscaSolicitacao {
  const valor = entrada.trim().toUpperCase();
  if (!identificadorSolicitacaoValido(valor)) return { status: "invalida" };
  const correspondencias = solicitacoes.filter(item => codigoCurto.test(valor)
    ? formatShortId(item.numeroSolicitacao) === valor
    : item.numeroSolicitacao.toUpperCase() === valor);
  if (correspondencias.length === 0) return { status: "nao_encontrada" };
  if (correspondencias.length > 1) return { status: "ambigua" };
  return { status: "encontrada", numeroSolicitacao: correspondencias[0].numeroSolicitacao };
}
