"use client";

import { useEffect, useId, useRef } from "react";
import { formatMoney } from "@/lib/format";
import { Button } from "./ui";

export function ConfirmacaoEncargos({ valorParcela, enviando, aoVoltar, aoConfirmar }: {
  valorParcela: number;
  enviando: boolean;
  aoVoltar: () => void;
  aoConfirmar: () => void;
}) {
  const dialog = useRef<HTMLDialogElement>(null);
  const titulo = useId();
  const descricao = useId();
  const multa = Math.round(valorParcela * 0.02 * 100) / 100;
  const mora = Math.round(valorParcela * 0.00033 * 10 * 100) / 100;

  useEffect(() => {
    const elemento = dialog.current;
    elemento?.showModal();
    return () => { elemento?.close(); };
  }, []);

  return <dialog ref={dialog} aria-labelledby={titulo} aria-describedby={descricao}
    onCancel={e => { e.preventDefault(); if (!enviando) aoVoltar(); }}
    className="m-auto max-h-[90dvh] w-[calc(100%-2rem)] max-w-xl overflow-y-auto rounded-xl border border-hairline bg-surface p-6 text-ink shadow-2xl backdrop:bg-black/70 sm:p-8">
    <h2 id={titulo} className="text-xl font-semibold">Antes de solicitar: entenda os encargos por atraso</h2>
    <div id={descricao} className="mt-4 space-y-4 text-sm text-ink-muted">
      <p>Se uma parcela for paga depois do vencimento, o valor aumenta a partir do primeiro dia de atraso:</p>
      <ul className="list-disc space-y-2 pl-5">
        <li><strong className="text-ink">Multa única de 2%</strong> sobre o valor original da parcela. Ela é cobrada uma vez, sem se repetir a cada dia.</li>
        <li><strong className="text-ink">Juros de mora simples de 0,033% por dia</strong> sobre o valor original, até a data do pagamento.</li>
      </ul>
      <div className="rounded-lg border border-hairline bg-paper p-4">
        <p className="font-medium text-ink">Exemplo com 10 dias de atraso</p>
        <p className="mt-2">Parcela-base de {formatMoney(valorParcela)} + multa de {formatMoney(multa)} + mora de {formatMoney(mora)} = <strong className="text-ink">{formatMoney(valorParcela + multa + mora)}</strong>.</p>
        <p className="mt-2 text-xs">Exemplo para esta prestação. No SAC, cada prestação tem seu próprio valor.</p>
      </div>
      <p>Após a aprovação, a aba <strong className="text-ink">Simular atraso</strong> permite consultar os encargos de cada parcela. A solicitação será enviada para análise ao confirmar abaixo.</p>
    </div>
    <div className="mt-6 flex flex-wrap justify-end gap-3">
      <Button type="button" variant="secondary" autoFocus disabled={enviando} onClick={aoVoltar}>Voltar à simulação</Button>
      <Button type="button" disabled={enviando} onClick={aoConfirmar}>{enviando ? "Enviando…" : "Confirmar solicitação"}</Button>
    </div>
  </dialog>;
}
