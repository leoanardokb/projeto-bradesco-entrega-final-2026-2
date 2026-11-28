"use client";

import { useState } from "react";

export function NoticeBar() {
  const [visivel, setVisivel] = useState(true);

  if (!visivel) return null;

  return (
    <div className="relative z-30 border-t border-hairline bg-surface text-ink sm:fixed sm:inset-x-0 sm:bottom-0">
      <div className="mx-auto flex max-w-content flex-wrap items-center gap-4 px-10 py-3 text-sm">
        <span className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-ink/10 text-xs">
          !
        </span>
        <p className="flex-1 text-ink-muted">
          Após o vencimento: multa única de 2% + mora simples de 0,033% por dia sobre o valor original da parcela.
          Consulte a aba “Simular atraso” no financiamento aprovado para ver o total.
        </p>
        <button
          onClick={() => setVisivel(false)}
          className="rounded-full border border-hairline bg-paper px-4 py-1.5 text-xs font-semibold text-ink hover:bg-paper-soft"
        >
          Entendi
        </button>
      </div>
    </div>
  );
}
