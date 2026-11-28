"use client";

import { useEffect, useState } from "react";
import { ApiError, obterBoletoPDF, obterTokenLocal } from "@/lib/api";
import { Button } from "./ui";
import { Notice } from "./Notice";

/** O PDF e consultado somente quando a area Pagar esta aberta. */
export function BoletoParcela({ parcelaId, numero, valorAtualizado }: {
  parcelaId: number;
  numero: number;
  valorAtualizado: number;
}) {
  const [url, setUrl] = useState<string | null>(null);
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState("");
  const [aviso, setAviso] = useState("");
  const [tentativa, setTentativa] = useState(0);

  useEffect(() => {
    let ativo = true;
    let urlCriada: string | null = null;
    const controlador = new AbortController();
    const token = obterTokenLocal();
    const atual = () => ativo && token === obterTokenLocal();
    setUrl(null); setErro(""); setAviso(""); setCarregando(true);
    obterBoletoPDF(parcelaId, controlador.signal)
      .then(blob => {
        if (!atual()) return;
        if (!blob.size || !blob.type.toLowerCase().includes("pdf")) throw new Error("PDF inválido.");
        urlCriada = URL.createObjectURL(blob);
        setUrl(urlCriada);
      })
      .catch(e => { if (atual()) setErro(e instanceof ApiError ? e.message : "Não foi possível carregar o boleto de demonstração."); })
      .finally(() => { if (atual()) setCarregando(false); });
    return () => {
      ativo = false;
      controlador.abort();
      if (urlCriada) URL.revokeObjectURL(urlCriada);
    };
  }, [parcelaId, valorAtualizado, tentativa]);

  function abrir() {
    if (!url) return;
    setAviso("");
    const aba = window.open(url, "_blank");
    if (aba) aba.opener = null;
    else setAviso("O navegador bloqueou a nova aba. Use Baixar PDF para visualizar o arquivo.");
  }

  return <div className="mb-5 min-w-0 whitespace-normal rounded-lg border border-hairline bg-surface p-4">
    <h3 className="text-sm font-semibold text-ink">Boleto de demonstração · parcela {numero}</h3>
    <p className="mt-2 text-xs text-ink-muted">Documento fictício, sem cobrança real. Abrir ou baixar o PDF apenas permite consultar o exemplo. Para marcar a parcela como paga no sistema, use a confirmação de pagamento simulado abaixo.</p>
    {carregando && <p className="mt-4 text-sm text-ink-muted" role="status">Gerando boleto fictício…</p>}
    {erro && <div className="mt-4 space-y-3"><Notice>{erro}</Notice><Button type="button" variant="secondary" onClick={() => setTentativa(t => t + 1)}>Tentar gerar novamente</Button></div>}
    {url && <>
      <div className="mt-4 flex flex-wrap items-center gap-3">
        <Button type="button" variant="secondary" onClick={abrir}>Abrir boleto em PDF</Button>
        <a href={url} download={`boleto-demonstracao-parcela-${numero}.pdf`} className="inline-flex items-center justify-center rounded-full border border-hairline bg-surface px-5 py-2.5 text-sm font-semibold text-ink hover:border-brand hover:text-accent">Baixar PDF</a>
      </div>
      <p className="mt-3 text-xs text-ink-muted">Se a prévia não aparecer no navegador, abra ou baixe o PDF pelos botões acima.</p>
      <iframe src={`${url}#toolbar=0`} title={`Boleto de demonstração da parcela ${numero}`} className="mt-3 h-[24rem] w-full min-w-0 rounded-md border border-hairline bg-white sm:h-[32rem]" />
    </>}
    {aviso && <p className="mt-3 text-sm text-amber" role="status">{aviso}</p>}
  </div>;
}
