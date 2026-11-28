import type {CronogramaParcela} from "@/lib/types";
import {formatMoney} from "@/lib/format";
export function CronogramaTable({linhas}:{linhas:CronogramaParcela[]}){
 return <div className="max-h-80 min-w-0 overflow-auto rounded-lg border border-hairline"><table className="w-full whitespace-nowrap text-right text-xs">
  <thead className="sticky top-0 bg-paper text-ink-muted"><tr>{["Parcela","Saldo inicial","Prestação","Juros","Amortização","Saldo final"].map(h=><th key={h} className="px-3 py-3 font-medium">{h}</th>)}</tr></thead>
  <tbody>{linhas.map(p=><tr key={p.numero} className="border-t border-hairline"><td className="px-3 py-2">{p.numero}</td>{[p.saldoInicial,p.prestacao,p.juros,p.amortizacao,p.saldoFinal].map((v,i)=><td key={i} className="px-3 py-2 font-mono">{formatMoney(v)}</td>)}</tr>)}</tbody>
 </table></div>;
}
