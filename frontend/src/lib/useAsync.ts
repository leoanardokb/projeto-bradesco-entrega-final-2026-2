"use client";

import { useEffect, useState } from "react";
import { ApiError, obterTokenLocal } from "./api";

interface AsyncState<T> {
  data: T | null;
  loading: boolean;
  error: string | null;
  reload: () => void;
}

/** Ignora respostas antigas apos desmontagem, recarga ou troca de sessao. */
export function useAsync<T>(fn: () => Promise<T>, deps: unknown[] = []): AsyncState<T> {
  const [data, setData] = useState<T | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [tick, setTick] = useState(0);

  useEffect(() => {
    let ativo = true;
    const token = obterTokenLocal();
    const atual = () => ativo && token === obterTokenLocal();
    setLoading(true);
    setError(null);
    fn()
      .then(result => { if (atual()) setData(result); })
      .catch(err => { if (atual()) { setData(null); setError(err instanceof ApiError ? err.message : "Erro inesperado."); } })
      .finally(() => { if (atual()) setLoading(false); });
    return () => { ativo = false; };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [...deps, tick]);

  return { data, loading, error, reload: () => setTick(t => t + 1) };
}
