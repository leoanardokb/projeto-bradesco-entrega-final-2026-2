"use client";

import { FormEvent, useEffect, useRef, useState } from "react";
import Link from "next/link";
import { useAuth } from "@/components/AuthProvider";
import { useRouter } from "next/navigation";
import { ApiError, listarBens, listarClientes, simular, solicitarFinanciamento } from "@/lib/api";
import { formatMoney } from "@/lib/format";
import { useAsync } from "@/lib/useAsync";
import { Button, Card, Field, PageHeader, Select, TextInput } from "@/components/ui";
import { Notice } from "@/components/Notice";
import { CronogramaTable } from "@/components/CronogramaTable";
import { ConfirmacaoEncargos } from "@/components/ConfirmacaoEncargos";
import type { SimulacaoResponse } from "@/lib/types";
import { validarSimulacao } from "@/lib/validation";

const initialForm = { clienteId: "", bemId: "", valorEntrada: "", prazoMeses: "24", taxaJurosMensal: "1.5", sistemaAmortizacao: "PRICE" };

export default function SimulacaoPage() {
  const router = useRouter();
  const { data: clientes } = useAsync(listarClientes);
  const cliente = clientes?.[0];
  const { usuario } = useAuth();
  const { data: bens } = useAsync(listarBens);

  const [form, setForm] = useState(initialForm);
  useEffect(() => {
    setForm((anterior) => ({ ...anterior, clienteId: cliente ? String(cliente.id) : "" }));
  }, [cliente?.id]);
  const versaoFormulario = useRef(0);
  const [resultado, setResultado] = useState<SimulacaoResponse | null>(null);
  const [simulando, setSimulando] = useState(false);
  const [solicitando, setSolicitando] = useState(false);
  const [mostrarAviso, setMostrarAviso] = useState(false);
  const [erro, setErro] = useState<string | null>(null);
  const bemSelecionado = bens?.find((bem) => String(bem.id) === form.bemId);

  function atualizarFormulario(chave: keyof typeof initialForm, valor: string) {
    versaoFormulario.current += 1;
    setForm((anterior) => ({ ...anterior, [chave]: valor }));
    setResultado(null); // impede criar proposta para dados alterados apos simular
    setErro(null);
  }

  async function handleSimular(e: FormEvent) {
    e.preventDefault();
    setErro(null);
    setResultado(null);
    const erros = validarSimulacao(form, bemSelecionado);
    if (erros.length) {
      setErro(erros.join(" "));
      return;
    }
    const versaoAtual = ++versaoFormulario.current;
    setSimulando(true);
    try {
      const resposta = await simular({
        bemId: Number(form.bemId),
        valorEntrada: Number(form.valorEntrada),
        prazoMeses: Number(form.prazoMeses),
        taxaJurosMensal: Number(form.taxaJurosMensal),
        sistemaAmortizacao: form.sistemaAmortizacao as "PRICE" | "SAC",
      });
      if (versaoAtual === versaoFormulario.current) setResultado(resposta);
    } catch (err) {
      if (versaoAtual === versaoFormulario.current) {
        setErro(err instanceof ApiError ? err.messages.join(" ") : "Erro inesperado.");
      }
    } finally {
      setSimulando(false);
    }
  }

  async function handleSolicitar() {
    if (solicitando) return;
    const erros = validarSimulacao(form, bemSelecionado);
    if (!resultado || erros.length) {
      setErro(erros.length ? erros.join(" ") : "Realize a simulação antes de enviar a solicitação.");
      return;
    }
    setErro(null);
    setSolicitando(true);
    try {
      const financiamento = await solicitarFinanciamento({
        clienteId: Number(form.clienteId),
        bemId: Number(form.bemId),
        valorEntrada: Number(form.valorEntrada),
        prazoMeses: Number(form.prazoMeses),
        taxaJurosMensal: Number(form.taxaJurosMensal),
        sistemaAmortizacao: form.sistemaAmortizacao as "PRICE" | "SAC",
      });
      router.push(`/financiamentos/detalhe?id=${financiamento.numeroSolicitacao}`);
    } catch (err) {
      setMostrarAviso(false);
      setErro(err instanceof ApiError ? err.messages.join(" ") : "Erro inesperado.");
      setSolicitando(false);
    }
  }

  return (
    <div>
      <PageHeader
        eyebrow="Bradesco"
        title="Simulação"
        description="Calcule as condições do financiamento e, se fizer sentido, converta em uma solicitação formal."
      />

      <div className="grid grid-cols-1 gap-8 lg:grid-cols-[24rem_minmax(0,1fr)]">
        <Card>
          <form className="flex flex-col gap-4" onSubmit={handleSimular}>
            <Field label="Cliente">
              <TextInput readOnly value={usuario?.nome ?? ""} />
            </Field>
            {!form.clienteId && <p className="text-sm text-ink-muted">Informe sua renda na área <Link href="/clientes/" className="text-accent underline">Cliente</Link> para simular e solicitar um financiamento.</p>}

            <Field label="Bem">
              <Select required value={form.bemId} onChange={(e) => atualizarFormulario("bemId", e.target.value)}>
                <option value="" disabled>
                  Selecione um bem
                </option>
                {(bens ?? []).map((b) => (
                  <option key={b.id} value={b.id}>
                    {b.tipo} {b.descricao ? `— ${b.descricao}` : ""} ({formatMoney(b.valor)})
                  </option>
                ))}
              </Select>
            </Field>

            <Field label="Sistema de amortização">
              <Select value={form.sistemaAmortizacao} onChange={e=>atualizarFormulario("sistemaAmortizacao",e.target.value)}>
                <option value="PRICE">Price — prestação base fixa</option><option value="SAC">SAC — amortização constante</option>
              </Select>
            </Field>
            <Field label="Valor de entrada">
              <TextInput
                required
                type="number"
                min="0"
                max={bemSelecionado ? Math.max(0, bemSelecionado.valor - 0.01) : 999999999.99}
                step="0.01"
                value={form.valorEntrada}
                onChange={(e) => atualizarFormulario("valorEntrada", e.target.value)}
              />
            </Field>

            <Field label="Prazo (meses)">
              <TextInput
                required
                type="number"
                min="1"
                max="420"
                step="1"
                value={form.prazoMeses}
                onChange={(e) => atualizarFormulario("prazoMeses", e.target.value)}
              />
            </Field>

            <Field label="Taxa de juros mensal (%)">
              <TextInput
                required
                type="number"
                min="0"
                max="20"
                step="0.01"
                value={form.taxaJurosMensal}
                onChange={(e) => atualizarFormulario("taxaJurosMensal", e.target.value)}
              />
            </Field>

            <p className="text-xs text-ink-muted">Para aprovação, a entrada deve cobrir ao menos 10% do bem; renda, idade e score são avaliados pelo sistema.</p>
            {erro && <Notice>{erro}</Notice>}

            <Button type="submit" disabled={simulando || !form.bemId || !form.clienteId}>
              {simulando ? "Calculando…" : "Simular"}
            </Button>
          </form>
        </Card>

        <div>
          {!resultado && (
            <Card className="flex h-full items-center justify-center text-center text-sm text-ink-muted">
              Preencha os dados ao lado e clique em “Simular” para ver o resultado aqui.
            </Card>
          )}

          {resultado && (
            <Card>
              <h2 className="mb-5 font-display font-semibold text-lg text-ink">Resultado da simulação</h2>
              <dl className="grid grid-cols-2 gap-x-6 gap-y-4 text-sm">
                <Linha label="Valor do bem" value={formatMoney(resultado.valorBem)} />
                <Linha label="Valor de entrada" value={formatMoney(resultado.valorEntrada)} />
                <Linha label="Valor financiado" value={formatMoney(resultado.valorFinanciado)} />
                <Linha label="Prazo" value={`${resultado.prazoMeses} parcelas`} />
                <Linha label="Taxa de juros" value={`${resultado.taxaJurosMensal}% a.m.`} />
                <Linha label="Juros totais" value={formatMoney(resultado.jurosTotal)} />
                <Linha label="Valor da parcela" value={formatMoney(resultado.valorParcela)} highlight />
                <Linha label="Soma das parcelas" value={formatMoney(resultado.valorTotalPago)} highlight />
                <Linha label="Última parcela" value={formatMoney(resultado.ultimaParcela)} />
                <Linha label="Total com entrada" value={formatMoney(resultado.totalComEntrada)} highlight />
                <Linha label="Percentual financiado" value={`${resultado.percentualFinanciado}%`} />
                <Linha label="Taxa efetiva anual" value={`${resultado.taxaAnualEfetiva}% a.a.`} />
              </dl>

              <div className="mt-6 min-w-0"><h3 className="mb-3 text-sm font-semibold">Cronograma de amortização — {resultado.sistemaAmortizacao}</h3>
                <CronogramaTable linhas={resultado.cronograma}/>
                <p className="mt-3 text-xs text-ink-muted">Juros sobre o saldo remanescente; última parcela ajustada em centavos para zerar o saldo. Taxa informada, sem IOF, tarifas, seguros ou indexadores; não representa o CET de uma oferta bancária.</p>
              </div>
              <div className="mt-6 border-t border-hairline pt-5">
                <p className="mb-3 text-sm text-ink-muted">
                  Converter esta simulação em uma proposta formal para <strong>{usuario?.nome}</strong>?
                  A proposta é enviada automaticamente para análise.
                </p>
                <Button onClick={() => setMostrarAviso(true)} disabled={solicitando || simulando || !form.clienteId}>
                  {solicitando ? "Enviando…" : "Solicitar financiamento"}
                </Button>
              </div>
            </Card>
          )}
        </div>
      </div>
      {mostrarAviso && resultado && <ConfirmacaoEncargos valorParcela={resultado.valorParcela} enviando={solicitando}
        aoVoltar={() => setMostrarAviso(false)} aoConfirmar={() => void handleSolicitar()} />}
    </div>
  );
}

function Linha({ label, value, highlight }: { label: string; value: string; highlight?: boolean }) {
  return (
    <div>
      <dt className="text-ink-muted">{label}</dt>
      <dd className={`font-mono ${highlight ? "text-lg text-accent" : "text-ink"}`}>{value}</dd>
    </div>
  );
}
