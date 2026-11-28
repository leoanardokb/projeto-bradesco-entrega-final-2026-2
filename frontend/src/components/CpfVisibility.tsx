"use client";

import { useId, useState } from "react";
import type { InputHTMLAttributes } from "react";
import { TextInput } from "@/components/ui";
import { formatarCpf } from "@/lib/validation";

/** A visibilidade e local a cada tela e inicia sempre desativada. */
export function CpfInput(props: Omit<InputHTMLAttributes<HTMLInputElement>, "type">) {
  const [visivel, setVisivel] = useState(false);
  const generatedId = useId();
  const inputId = props.id ?? generatedId;

  return (
    <div className="relative">
      <TextInput {...props} id={inputId} type={visivel ? "text" : "password"}
        autoComplete="off" inputMode="numeric" aria-label="CPF" className="pr-20" />
      <button type="button" aria-controls={inputId} aria-pressed={visivel}
        aria-label={visivel ? "Ocultar CPF" : "Mostrar CPF"}
        onClick={() => setVisivel((atual) => !atual)}
        className="absolute inset-y-0 right-3 text-xs font-medium text-accent hover:text-ink">
        {visivel ? "Ocultar" : "Mostrar"}
      </button>
    </div>
  );
}

export function CpfValue({ cpf }: { cpf: string }) {
  const [visivel, setVisivel] = useState(false);
  const valueId = useId();

  return (
    <span className="flex flex-wrap items-center gap-3">
      <span id={valueId} className="font-mono tracking-wide" aria-live="polite">
        {cpf ? (visivel ? formatarCpf(cpf) : "•••.•••.•••-••") : "—"}
      </span>
      <button type="button" disabled={!cpf} aria-controls={valueId} aria-pressed={visivel}
        aria-label={visivel ? "Ocultar CPF" : "Mostrar CPF"}
        onClick={() => setVisivel((atual) => !atual)}
        className="rounded-md px-1.5 py-1 text-xs font-semibold text-accent hover:bg-brand-soft disabled:opacity-50">
        {visivel ? "Ocultar" : "Mostrar"}
      </button>
    </span>
  );
}
