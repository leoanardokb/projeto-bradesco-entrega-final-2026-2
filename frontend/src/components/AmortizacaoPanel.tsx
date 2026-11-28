"use client";
import {FormEvent,useState} from "react";
import {ApiError,simularAmortizacao,confirmarAmortizacao,listarAmortizacoes} from "@/lib/api";
import {useAsync} from "@/lib/useAsync";
import {formatMoney,formatDate} from "@/lib/format";
import {valorMonetarioValido} from "@/lib/validation";
import type {AmortizacaoResponse,FinanciamentoResponse,ModalidadeAmortizacao} from "@/lib/types";
import {Card,Button,Field,Select,TextInput} from "./ui";
import {Notice} from "./Notice";
import {CronogramaTable} from "./CronogramaTable";
export function AmortizacaoPanel({financiamento:f,aoConfirmar}:{financiamento:FinanciamentoResponse;aoConfirmar:()=>void}){
 const [valor,setValor]=useState(""),[modalidade,setModalidade]=useState<ModalidadeAmortizacao>("REDUZIR_PRAZO"),[previa,setPrevia]=useState<AmortizacaoResponse|null>(null),[ocupado,setOcupado]=useState(false),[erro,setErro]=useState(""),[sucesso,setSucesso]=useState("");
 const historico=useAsync(()=>listarAmortizacoes(f.numeroSolicitacao),[f.numeroSolicitacao,f.versao]);
 function invalidar(){setPrevia(null);setErro("");setSucesso("");}
 async function simular(e:FormEvent){e.preventDefault();setErro("");setSucesso("");setPrevia(null);
  if(!valorMonetarioValido(valor)){setErro("Informe um valor positivo com até duas casas decimais.");return;}
  setOcupado(true);try{setPrevia(await simularAmortizacao(f.numeroSolicitacao,{valor:Number(valor),modalidade}));}
  catch(e){setErro(e instanceof ApiError?e.message:"Não foi possível simular a amortização.");}finally{setOcupado(false);}
 }
 async function confirmar(){if(!previa)return;setOcupado(true);setErro("");try{
  await confirmarAmortizacao(f.numeroSolicitacao,{valor:previa.valor,modalidade:previa.modalidade,versaoEsperada:previa.versao,dataReferencia:previa.dataReferencia});
  setPrevia(null);setValor("");setSucesso("Pagamento antecipado registrado. O cronograma foi atualizado.");historico.reload();aoConfirmar();
 }catch(e){setErro(e instanceof ApiError?e.message:"Não foi possível confirmar.");setPrevia(null);aoConfirmar();}finally{setOcupado(false);}}
 return <Card className="mb-8 min-w-0"><h2 className="text-lg font-semibold">Amortização e quitação antecipada</h2>
  <p className="mt-2 text-sm text-ink-muted">Antecipe um valor e confira o novo cronograma antes de confirmar. O saldo para quitação considera o desconto dos juros futuros à taxa contratada.</p>
  {f.status==="APROVADO"&&<form onSubmit={simular} className="mt-5 grid items-end gap-4 md:grid-cols-[1fr_1fr_auto]">
   <Field label="Valor a antecipar"><TextInput required type="number" min="0.01" max={f.saldoDevedor} step="0.01" value={valor} onChange={e=>{setValor(e.target.value);invalidar();}}/></Field>
   <Field label="Objetivo da amortização"><Select value={modalidade} onChange={e=>{setModalidade(e.target.value as ModalidadeAmortizacao);invalidar();}}><option value="REDUZIR_PRAZO">Reduzir prazo</option><option value="REDUZIR_PARCELA">Reduzir valor das parcelas</option></Select></Field>
   <Button disabled={ocupado}>{ocupado?"Calculando…":"Simular antecipação"}</Button>
  </form>}
  {f.status==="APROVADO"&&<div className="mt-3 flex flex-wrap items-center gap-3 text-xs text-ink-muted"><span>Quitação total hoje: {formatMoney(f.saldoDevedor)}.</span><button type="button" className="text-accent underline" onClick={()=>{setValor(f.saldoDevedor.toFixed(2));invalidar();}}>Usar valor de quitação</button>{f.sistemaAmortizacao==="SAC"&&<span>No SAC, reduzir prazo mantém a amortização-base.</span>}</div>}
  {erro&&<div className="mt-4"><Notice>{erro}</Notice></div>}{sucesso&&<p role="status" className="mt-4 text-sm text-success">{sucesso}</p>}
  {previa&&<div className="mt-6 space-y-5"><div className="grid gap-4 sm:grid-cols-2"><Resumo title="Antes" saldo={previa.saldoAntes} n={previa.parcelasAntes} parcela={previa.parcelaAntes}/><Resumo title="Depois" saldo={previa.saldoDepois} n={previa.parcelasDepois} parcela={previa.parcelaDepois}/></div>
   <p className="text-sm">Economia estimada de juros futuros: <strong className="text-success">{formatMoney(previa.economiaJuros)}</strong>. Taxa mantida: {previa.taxaJurosMensal}% a.m.</p>
   {previa.cronograma[0]?.amortizacao<0&&<Notice>O primeiro vencimento remanescente está mais distante porque parcelas anteriores já foram antecipadas. Os juros desse intervalo superam a primeira prestação; confira a evolução do saldo no cronograma.</Notice>}
   {previa.cronograma.length>0&&<details><summary className="mb-3 cursor-pointer text-sm text-accent">Ver novo cronograma</summary><CronogramaTable linhas={previa.cronograma}/></details>}
   <p className="text-xs text-ink-muted">Prévia calculada em {formatDate(previa.dataReferencia)}. O histórico de pagamentos e as condições originais da minuta serão preservados.</p>
   <Button type="button" onClick={confirmar} disabled={ocupado}>{ocupado?"Registrando…":`Confirmar antecipação de ${formatMoney(previa.valor)}`}</Button>
  </div>}
  {Boolean(historico.data?.length)&&<div className="mt-7"><h3 className="mb-3 text-sm font-semibold">Histórico de amortizações</h3><div className="overflow-x-auto"><table className="w-full whitespace-nowrap text-left text-xs"><thead className="text-ink-muted"><tr><th className="py-2">Data</th><th>Objetivo</th><th>Valor</th><th>Parcelas antes / depois</th></tr></thead><tbody>{historico.data?.map(a=><tr key={a.id} className="border-t border-hairline"><td className="py-3 pr-3">{formatDate(a.data)}</td><td className="pr-3">{a.modalidade==="REDUZIR_PRAZO"?"Reduzir prazo":"Reduzir parcela"}</td><td className="pr-3">{formatMoney(a.valor)}</td><td>{a.parcelasAntes} / {a.parcelasDepois}</td></tr>)}</tbody></table></div></div>}
  {historico.error&&<div className="mt-4"><Notice>{historico.error}</Notice></div>}
 </Card>;
}
function Resumo({title,saldo,n,parcela}:{title:string;saldo:number;n:number;parcela:number}){return <div className="rounded-lg border border-hairline bg-paper p-4"><h3 className="mb-3 font-semibold">{title}</h3><dl className="grid grid-cols-2 gap-2 text-sm"><dt className="text-ink-muted">Saldo hoje</dt><dd className="text-right font-mono">{formatMoney(saldo)}</dd><dt className="text-ink-muted">Parcelas restantes</dt><dd className="text-right">{n}</dd><dt className="text-ink-muted">Próxima parcela</dt><dd className="text-right font-mono">{formatMoney(parcela)}</dd></dl></div>;}
