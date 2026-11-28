"use client";

import { FormEvent, useEffect, useRef, useState } from "react";
import { ApiError, simularAtrasoParcela } from "@/lib/api";
import { formatDate, formatMoney } from "@/lib/format";
import type { ParcelaResponse, SimulacaoAtrasoResponse } from "@/lib/types";
import { Button, Card, Field, Select, TextInput } from "./ui";
import { Notice } from "./Notice";

export function SimulacaoAtrasoPanel({ parcelas, carregando, erroConsulta }: {
  parcelas: ParcelaResponse[];
  carregando: boolean;
  erroConsulta: string | null;
}) {
  const pendentes = parcelas.filter(p => p.status !== "PAGA");
  const [parcelaId, setParcelaId] = useState("");
  const [dias, setDias] = useState("10");
  const [resultado, setResultado] = useState<SimulacaoAtrasoResponse | null>(null);
  const [ocupado, setOcupado] = useState(false);
  const [erro, setErro] = useState("");
  const versao = useRef(0);
  const selecionada = pendentes.find(p => String(p.id) === parcelaId) ?? pendentes[0];
  useEffect(() => () => { versao.current++; }, []);

  function invalidar() { versao.current++; setResultado(null); setErro(""); setOcupado(false); }
  async function simular(e: FormEvent) {
    e.preventDefault();
    setResultado(null); setErro("");
    if (!selecionada || !/^\d+$/.test(dias) || Number(dias) > 3650) {
      setErro("Selecione uma parcela e informe de 0 a 3.650 dias de atraso."); return;
    }
    const atual = ++versao.current;
    setOcupado(true);
    try {
      const previa = await simularAtrasoParcela(selecionada.id, Number(dias));
      if (atual === versao.current) setResultado(previa);
    } catch (e) {
      if (atual === versao.current) setErro(e instanceof ApiError ? e.message : "Não foi possível calcular os encargos.");
    } finally { if (atual === versao.current) setOcupado(false); }
  }

  return <Card className="min-w-0">
    <h2 className="text-lg font-semibold">Quanto pagarei se atrasar?</h2>
    <p className="mt-2 text-sm text-ink-muted">Escolha uma parcela em aberto e informe quantos dias depois do vencimento ela seria paga. Esta consulta não registra pagamento nem altera o financiamento.</p>
    <div className="mt-4 rounded-lg border border-hairline bg-paper p-4 text-sm text-ink-muted">
      <p><strong className="text-ink">Multa única de 2%</strong> após o vencimento + <strong className="text-ink">mora simples de 0,033% por dia</strong>, ambas sobre o valor original da parcela.</p>
      <p className="mt-2">Os juros contratuais já fazem parte da prestação. Aqui são acrescentados somente os encargos por atraso. No vencimento (0 dias), não há multa nem mora.</p>
    </div>
    {carregando && <p role="status" className="mt-5 text-sm">Carregando parcelas…</p>}
    {erroConsulta && <div className="mt-5"><Notice>{erroConsulta}</Notice></div>}
    {!carregando && !erroConsulta && pendentes.length === 0 && <p className="mt-5 text-sm text-ink-muted">Não há parcelas em aberto para simular.</p>}
    {!carregando && pendentes.length > 0 && <form onSubmit={simular} className="mt-5 grid items-end gap-4 md:grid-cols-[minmax(0,1fr)_14rem_auto]">
      <Field label="Parcela para simular atraso"><Select aria-label="Parcela para simular atraso" value={selecionada?.id ?? ""} onChange={e => { setParcelaId(e.target.value); invalidar(); }}>
        {pendentes.map(p => <option key={p.id} value={p.id}>Parcela {p.numero} · {formatDate(p.dataVencimento)} · {formatMoney(p.valorOriginal)}</option>)}
      </Select></Field>
      <Field label="Dias após o vencimento"><TextInput required aria-label="Dias após o vencimento" type="number" min="0" max="3650" step="1" value={dias} onChange={e => { setDias(e.target.value); invalidar(); }} /></Field>
      <Button type="submit" disabled={ocupado}>{ocupado ? "Calculando…" : "Calcular atraso"}</Button>
    </form>}
    {erro && <div className="mt-5"><Notice>{erro}</Notice></div>}
    {resultado && <div className="mt-6" role="status" aria-live="polite">
      <p className="text-sm">Parcela {resultado.numero}: vencimento em <strong>{formatDate(resultado.dataVencimento)}</strong>, pagamento simulado em <strong>{formatDate(resultado.dataPagamentoSimulada)}</strong> ({resultado.diasAtraso} {resultado.diasAtraso === 1 ? "dia" : "dias"} de atraso).</p>
      <dl className="mt-4 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <Valor label="Valor original" valor={resultado.valorOriginal} />
        <Valor label="Multa única (2%)" valor={resultado.multa} />
        <Valor label="Mora (0,033% por dia)" valor={resultado.jurosMora} />
        <Valor label="Total na data simulada" valor={resultado.valorTotal} destaque />
      </dl>
      <p className="mt-4 text-xs text-ink-muted">Encargos adicionados: {formatMoney(resultado.multa + resultado.jurosMora)}. O pagamento efetivo usa o valor calculado para a data em que for registrado.</p>
    </div>}
  </Card>;
}

function Valor({ label, valor, destaque }: { label: string; valor: number; destaque?: boolean }) {
  return <div className={`min-w-0 rounded-lg border p-4 ${destaque ? "border-brand bg-brand-soft" : "border-hairline bg-paper"}`}>
    <dt className="text-xs text-ink-muted">{label}</dt><dd className={`mt-2 break-words font-mono text-lg ${destaque ? "text-accent" : "text-ink"}`}>{formatMoney(valor)}</dd>
  </div>;
}
