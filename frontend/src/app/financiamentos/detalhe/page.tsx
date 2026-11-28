"use client";
import {Suspense,useEffect,useState} from "react";
import {useSearchParams} from "next/navigation";
import {ApiError,buscarContrato,buscarFinanciamento,listarParcelas,pagarParcela,obterMinutaPDF} from "@/lib/api";
import {formatDate,formatMoney,formatShortId,statusFinanciamentoLabel,statusFinanciamentoTone,statusParcelaLabel,statusParcelaTone} from "@/lib/format";
import {useAsync} from "@/lib/useAsync";
import {Button,Card,PageHeader,TextInput} from "@/components/ui";
import {StatusPill} from "@/components/StatusPill";
import {Notice} from "@/components/Notice";
import {AmortizacaoPanel} from "@/components/AmortizacaoPanel";
import {SimulacaoAtrasoPanel} from "@/components/SimulacaoAtrasoPanel";
import {BoletoParcela} from "@/components/BoletoParcela";
import {StatusPagamentos} from "@/components/StatusPagamentos";
import type {ParcelaResponse} from "@/lib/types";
import {validarPagamento} from "@/lib/validation";
export default function DetalhePage(){return <Suspense fallback={<p>Carregando…</p>}><Detalhe/></Suspense>;}
function Detalhe(){
 const numero=useSearchParams().get("id")??"";
 const fState=useAsync(()=>numero?buscarFinanciamento(numero):Promise.reject(new ApiError(0,["Número da solicitação não informado."])),[numero]);
 const pState=useAsync(()=>numero?listarParcelas(numero):Promise.resolve([]),[numero]);
 const f=fState.data;const temContrato=f?.status==="APROVADO"||f?.status==="QUITADO";
 const cState=useAsync(()=>temContrato&&numero?buscarContrato(numero):Promise.resolve(null),[numero,temContrato]);
 const [pdfErro,setPdfErro]=useState(""),[pdfOcupado,setPdfOcupado]=useState(false);
 const [aba,setAba]=useState<"parcelas"|"atraso">("parcelas");
 const [parcelaParaPagar,setParcelaParaPagar]=useState<number|null>(null);
 const parcelaSelecionada=pState.data?.find(p=>p.id===parcelaParaPagar&&p.status!=="PAGA");
 useEffect(()=>{if(parcelaParaPagar!==null){const area=document.getElementById("pagamento-simulado");area?.focus({preventScroll:true});area?.scrollIntoView({behavior:"smooth",block:"start"});}},[parcelaParaPagar]);
 function recarregar(){fState.reload();pState.reload();cState.reload();}
 async function pdf(){setPdfErro("");setPdfOcupado(true);const aba=window.open("about:blank","_blank");if(aba)aba.opener=null;
  try{const blob=await obterMinutaPDF(numero);const url=URL.createObjectURL(blob);if(aba)aba.location.href=url;else{const a=document.createElement("a");a.href=url;a.download=`contrato-${numero}.pdf`;a.click();}window.setTimeout(()=>URL.revokeObjectURL(url),300000);}
  catch(e){aba?.close();setPdfErro(e instanceof ApiError?e.message:"Não foi possível gerar o PDF.");}finally{setPdfOcupado(false);}
 }
 if(fState.loading)return <p role="status">Carregando financiamento…</p>;
 if(fState.error||!f)return <Notice>{fState.error??"Financiamento não encontrado."}</Notice>;
 return <div className="min-w-0"><PageHeader eyebrow="Bradesco · Financiamento" title={`Solicitação ${formatShortId(f.numeroSolicitacao)}`} description={`${f.clienteNome} · ${f.bemDescricao??"Bem sem descrição"}`}
  action={<div className="flex flex-wrap items-center gap-3"><StatusPill label={statusFinanciamentoLabel[f.status]} tone={statusFinanciamentoTone[f.status]}/><StatusPagamentos financiamento={f}/></div>}/>
  {f.status==="APROVADO"&&f.parcelasAtrasadas>0&&<div className="mb-6"><Notice>{f.parcelasAtrasadas===1?"Há 1 parcela vencida em aberto.":`Há ${f.parcelasAtrasadas} parcelas vencidas em aberto.`} Os valores de pagamento hoje já incluem a multa e a mora calculadas para a data atual.</Notice></div>}
  {f.status==="REPROVADO"&&f.motivoReprovacao&&<div className="mb-6"><Notice>Motivo da reprovação: {f.motivoReprovacao}</Notice></div>}
  <div className="mb-7 grid gap-4 sm:grid-cols-2 lg:grid-cols-4"><Resumo label="Valor financiado" value={formatMoney(f.valorFinanciado)}/><Resumo label="Próxima parcela / parcela-base" value={formatMoney(f.valorParcela)}/><Resumo label="Parcelas em aberto" value={String(f.parcelasPendentes)}/><Resumo label="Quitação hoje" value={formatMoney(f.saldoDevedor)}/></div>
  {temContrato&&<Card className="mb-7"><div className="flex flex-wrap items-start justify-between gap-4"><div><h2 className="text-lg font-semibold">Contrato</h2><p className="mt-2 text-xs text-ink-muted">Condições originais da emissão; a minuta também apresenta o cronograma vigente e o histórico de amortizações.</p></div><Button type="button" onClick={pdf} disabled={pdfOcupado}>{pdfOcupado?"Gerando PDF…":"Visualizar minuta em PDF"}</Button></div>
   {cState.loading&&<p className="mt-4">Carregando contrato…</p>}{cState.error&&<Notice>{cState.error}</Notice>}{pdfErro&&<Notice>{pdfErro}</Notice>}
   {cState.data&&<dl className="mt-5 grid gap-4 text-sm sm:grid-cols-2 lg:grid-cols-4"><Linha label="Número do contrato" value={cState.data.numeroContrato}/><Linha label="Emitido em" value={formatDate(cState.data.dataEmissao)}/><Linha label="Taxa contratada" value={`${cState.data.taxaJurosMensal}% a.m.`}/><Linha label="Soma original das parcelas" value={formatMoney(cState.data.valorTotalPago)}/><Linha label="Sistema" value={f.sistemaAmortizacao}/><Linha label="Taxa efetiva anual" value={`${f.taxaAnualEfetiva}%`}/><Linha label="Parcelas pagas" value={String(f.parcelasPagas)}/><Linha label="Soma das parcelas em aberto" value={formatMoney(f.totalParcelasPendentes)}/></dl>}
   <p className="mt-5 text-xs text-ink-muted">Minuta demonstrativa, sem validade jurídica ou executiva. A simulação não inclui IOF, seguros, tarifas ou correção por índices.</p>
  </Card>}
  {temContrato&&<AmortizacaoPanel financiamento={f} aoConfirmar={recarregar}/>}
  {f.status==="APROVADO"&&<div className="mb-5 flex gap-2 overflow-x-auto border-b border-hairline pb-3" role="tablist" aria-label="Consultar parcelas e atraso">
   {([{id:"parcelas",texto:"Parcelas e pagamentos"},{id:"atraso",texto:"Simular atraso"}] as const).map(item=><button key={item.id} type="button" role="tab" id={`aba-${item.id}`} aria-controls={`painel-${item.id}`} aria-selected={aba===item.id} tabIndex={aba===item.id?0:-1}
    onClick={()=>setAba(item.id)} onKeyDown={e=>{if(["ArrowLeft","ArrowRight","Home","End"].includes(e.key)){e.preventDefault();const proxima=e.key==="Home"?"parcelas":e.key==="End"?"atraso":aba==="parcelas"?"atraso":"parcelas";setAba(proxima);document.getElementById(`aba-${proxima}`)?.focus();}}}
    className={`shrink-0 rounded-full border px-4 py-2 text-sm font-semibold ${aba===item.id?"border-brand bg-brand-soft text-accent":"border-hairline bg-surface text-ink-muted"}`}>{item.texto}</button>)}
  </div>}
  <section id="painel-atraso" role="tabpanel" aria-labelledby="aba-atraso" hidden={f.status!=="APROVADO"||aba!=="atraso"}>
   {f.status==="APROVADO"&&aba==="atraso"&&<SimulacaoAtrasoPanel parcelas={pState.data??[]} carregando={pState.loading} erroConsulta={pState.error}/>}
  </section>
  <section id="painel-parcelas" role={f.status==="APROVADO"?"tabpanel":undefined} aria-labelledby={f.status==="APROVADO"?"aba-parcelas":undefined} hidden={f.status==="APROVADO"&&aba!=="parcelas"}>
  <h2 className="mb-3 text-lg font-semibold">Parcelas e evolução do saldo</h2>
  <p className="mb-4 text-xs text-ink-muted">A prestação original é a prevista no vencimento. O valor para pagamento hoje inclui desconto dos juros futuros ou os encargos por atraso, conforme a data.</p>
  {parcelaSelecionada&&<div id="pagamento-simulado" role="region" aria-label={`Pagamento simulado da parcela ${parcelaSelecionada.numero}`} tabIndex={-1} className="mb-6 scroll-mt-40 rounded-xl border border-brand bg-surface p-4 outline-none sm:p-5">
   <PagamentoParcela key={parcelaSelecionada.id} parcela={parcelaSelecionada} aoFechar={()=>{const id=parcelaParaPagar;setParcelaParaPagar(null);window.requestAnimationFrame(()=>document.getElementById(`pagar-parcela-${id}`)?.focus());}} aoPagar={()=>{setParcelaParaPagar(null);recarregar();}}/>
  </div>}
  {pState.error&&<Notice>{pState.error}</Notice>}
  <div className="max-w-full overflow-x-auto rounded-xl border border-hairline bg-surface"><table className="w-full whitespace-nowrap text-left text-xs"><thead className="border-b border-hairline text-ink-muted"><tr>{["Nº","Vencimento","Prestação original","Juros contratuais","Amortização","Saldo projetado","Valor hoje / pago","Pago em","Status",""].map((h,i)=><th key={i} className="px-3 py-3 font-medium">{h}</th>)}</tr></thead><tbody>
   {pState.loading&&<tr><td colSpan={10} className="px-4 py-6">Carregando…</td></tr>}
   {!pState.loading&&!pState.data?.length&&<tr><td colSpan={10} className="px-4 py-6 text-ink-muted">Nenhuma parcela em aberto neste cronograma.</td></tr>}
   {pState.data?.map(p=><ParcelaRow key={p.id} parcela={p} aberta={parcelaParaPagar===p.id} aoAbrir={()=>setParcelaParaPagar(atual=>atual===p.id?null:p.id)}/>)}</tbody></table></div>
  </section>
 </div>;
}
function ParcelaRow({parcela:p,aberta,aoAbrir}:{parcela:ParcelaResponse;aberta:boolean;aoAbrir:()=>void}){
 return <tr className="border-t border-hairline"><td className="px-3 py-3">{p.numero}</td><td className="px-3 py-3">{formatDate(p.dataVencimento)}</td>{[p.valorOriginal,p.juros,p.amortizacao,p.saldoFinal,p.valorAtualizado].map((v,i)=><td key={i} className="px-3 py-3 text-right font-mono">{v==null?"—":formatMoney(v)}</td>)}<td className="px-3 py-3">{formatDate(p.dataPagamento)}</td><td className="px-3 py-3"><StatusPill label={statusParcelaLabel[p.status]} tone={statusParcelaTone[p.status]}/></td><td className="px-3 py-3">{p.status!=="PAGA"&&<Button id={`pagar-parcela-${p.id}`} type="button" variant="secondary" aria-expanded={aberta} aria-controls={aberta?"pagamento-simulado":undefined} onClick={aoAbrir}>{aberta?"Fechar":"Pagar"}</Button>}</td></tr>;
}
function PagamentoParcela({parcela:p,aoPagar,aoFechar}:{parcela:ParcelaResponse;aoPagar:()=>void;aoFechar:()=>void}){
 const [valor,setValor]=useState(String(p.valorAtualizado)),[ocupado,setOcupado]=useState(false),[erro,setErro]=useState("");
 async function pagar(){const erros=validarPagamento(valor,p.valorAtualizado);if(erros.length){setErro(erros.join(" "));return;}setOcupado(true);setErro("");try{await pagarParcela(p.id,{valorPago:Number(valor)});aoPagar();}catch(e){setErro(e instanceof ApiError?e.message:"Não foi possível registrar o pagamento simulado.");}finally{setOcupado(false);}}
 return <><div className="mb-4 flex flex-wrap items-center justify-between gap-3"><h2 className="text-lg font-semibold">Pagamento de demonstração · parcela {p.numero}</h2><Button type="button" variant="secondary" onClick={aoFechar} disabled={ocupado}>Fechar pagamento</Button></div>
  <BoletoParcela parcelaId={p.id} numero={p.numero} valorAtualizado={p.valorAtualizado}/>
  <div className="rounded-lg border border-hairline bg-paper p-4"><h3 className="text-sm font-semibold">Registrar pagamento simulado</h3><p className="mt-2 text-xs text-ink-muted">Esta ação marca a parcela como paga apenas neste projeto. Não movimenta dinheiro e não comprova pagamento bancário.</p>
   <div className="mt-4 flex flex-wrap items-end gap-4"><label className="block text-xs text-ink-muted">Valor a registrar<TextInput aria-label={`Valor do pagamento da parcela ${p.numero}`} type="number" min="0.01" step="0.01" value={valor} onChange={e=>setValor(e.target.value)}/></label><Button type="button" onClick={pagar} disabled={ocupado}>{ocupado?"Registrando…":"Confirmar pagamento (simulação)"}</Button></div>
   {p.valorAtualizado<p.valorOriginal&&<p className="mt-3 text-xs text-success">Desconto por antecipação: {formatMoney(p.valorOriginal-p.valorAtualizado)}.</p>}{p.diasAtraso>0&&<p className="mt-3 text-xs text-amber">Multa única: {formatMoney(p.multa)} · Mora até hoje: {formatMoney(p.jurosMora)}.</p>}
   {erro&&<p role="alert" className="mt-3 whitespace-normal text-sm text-brick">{erro}</p>}
  </div></>;
}
function Resumo({label,value}:{label:string;value:string}){return <Card><p className="text-sm text-ink-muted">{label}</p><p className="mt-2 break-words font-mono text-xl">{value}</p></Card>;}
function Linha({label,value}:{label:string;value:string}){return <div><dt className="text-ink-muted">{label}</dt><dd className="mt-1 font-medium">{value}</dd></div>;}
