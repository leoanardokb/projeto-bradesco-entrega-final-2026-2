"use client";
import {FormEvent,useState} from "react";
import {ApiError,criarBem,editarBem,listarBens} from "@/lib/api";
import {useAsync} from "@/lib/useAsync";
import {formatMoney} from "@/lib/format";
import {valorMonetarioValido} from "@/lib/validation";
import {Button,Card,Field,PageHeader,Select,TextInput} from "@/components/ui";
import {Notice} from "@/components/Notice";
import type {Bem,CategoriaBem,DadosBem} from "@/lib/types";
const categorias=[{id:"VEICULO",nome:"Veículo",icon:"◈"},{id:"IMOVEL",nome:"Imóvel",icon:"⌂"},{id:"OUTROS",nome:"Outros bens",icon:"◇"}] as const;
const carros=["Audi","BMW","BYD","Chevrolet","Citroën","Fiat","Ford","Honda","Hyundai","Jeep","Kia","Mercedes-Benz","Mitsubishi","Nissan","Peugeot","Renault","Toyota","Volkswagen","Volvo"];
const motos=["BMW","Ducati","Haojue","Honda","Kawasaki","Royal Enfield","Shineray","Suzuki","Triumph","Yamaha"];
const estados="AC AL AP AM BA CE DF ES GO MA MT MS MG PA PB PR PE PI RJ RN RS RO RR SC SP SE TO".split(" ");
const inicial={categoria:"VEICULO" as CategoriaBem,tipo:"",descricao:"",valor:"",tipoVeiculo:"Carro",marca:"",modelo:"",ano:"",cor:"",identificacao:"",condicao:"NOVO",tipoImovel:"Apartamento",estado:"",cidade:"",bairro:"",cep:"",logradouro:"",numero:""};
export default function BensPage(){
 const {data:bens,loading,error,reload}=useAsync(listarBens);
 const [form,setForm]=useState(inicial),[id,setId]=useState<number|null>(null),[enviando,setEnviando]=useState(false),[erro,setErro]=useState(""),[filtro,setFiltro]=useState("TODOS");
 function alterar(campo:keyof typeof inicial,valor:string){setErro("");setForm(atual=>({...atual,[campo]:valor}));}
 function iniciarEdicao(b:Bem){const d=b.detalhes??{};setForm({...inicial,...Object.fromEntries(Object.entries(d).map(([k,v])=>[k,v==null?"":String(v)])),categoria:b.categoria,tipo:b.tipo,modelo:d.modelo??b.tipo,descricao:b.descricao??"",valor:String(b.valor),tipoImovel:d.tipoImovel??b.tipo});setId(b.id);setErro("");window.scrollTo({top:0,behavior:"smooth"});}
 async function salvar(e:FormEvent){e.preventDefault();setErro("");
  if(!valorMonetarioValido(form.valor)){setErro("Informe um valor positivo com até duas casas decimais.");return;}
  const tipo=form.categoria==="VEICULO"?form.modelo:form.categoria==="IMOVEL"?form.tipoImovel:form.tipo;
  if(tipo.trim().length<2||tipo.length>60){setErro("Informe um tipo ou modelo com 2 a 60 caracteres.");return;}
  if(form.ano&&(!/^\d{4}$/.test(form.ano)||Number(form.ano)<1900||Number(form.ano)>new Date().getFullYear()+1)){setErro("Informe um ano válido até o próximo ano.");return;}
  if(form.cep&&!/^\d{5}-?\d{3}$/.test(form.cep)){setErro("Informe um CEP com oito dígitos.");return;}
  const detalhes:DadosBem={condicao:form.condicao};
  if(form.categoria==="VEICULO")Object.assign(detalhes,{tipoVeiculo:form.tipoVeiculo,marca:form.marca.trim(),modelo:form.modelo.trim(),ano:form.ano?Number(form.ano):undefined,cor:form.cor,identificacao:form.identificacao});
  if(form.categoria==="IMOVEL")Object.assign(detalhes,{tipoImovel:form.tipoImovel,estado:form.estado,cidade:form.cidade,bairro:form.bairro,cep:form.cep,logradouro:form.logradouro,numero:form.numero});
  setEnviando(true);try{const body={tipo:tipo.trim(),descricao:form.descricao.trim(),valor:Number(form.valor),categoria:form.categoria,detalhes};if(id)await editarBem(id,body);else await criarBem(body);setId(null);setForm({...inicial,categoria:form.categoria});reload();}
  catch(e){setErro(e instanceof ApiError?e.message:"Não foi possível salvar o bem.");}finally{setEnviando(false);}
 }
 return <div><PageHeader eyebrow="Bradesco" title="Bens" description="Cadastre e consulte os veículos, imóveis e outros bens vinculados à sua conta."/>
  <div className="mb-7 grid gap-3 sm:grid-cols-3">{categorias.map(c=><button key={c.id} type="button" aria-pressed={form.categoria===c.id} onClick={()=>{setForm({...inicial,categoria:c.id});setId(null);setErro("");}}
   className={`flex items-center gap-3 rounded-xl border p-5 text-left ${form.categoria===c.id?"border-brand bg-brand-soft text-accent":"border-hairline bg-surface text-ink"}`}><span aria-hidden="true" className="text-2xl">{c.icon}</span><span className="font-semibold">{c.nome}</span></button>)}</div>
  <div className="grid min-w-0 gap-7 lg:grid-cols-[24rem_minmax(0,1fr)]">
   <Card><h2 className="mb-5 text-lg font-semibold">{id?"Editar bem":"Novo bem"}</h2><form onSubmit={salvar} className="space-y-4">
    {form.categoria==="VEICULO"&&<>
     <Field label="Tipo de veículo"><Select value={form.tipoVeiculo} onChange={e=>{setForm({...form,tipoVeiculo:e.target.value,marca:""});}}>{["Carro","Moto","Caminhão","Utilitário","Outro"].map(s=><option key={s}>{s}</option>)}</Select></Field>
     <Field label="Marca ou fabricante"><TextInput required list="marcas-bem" maxLength={60} value={form.marca} onChange={e=>alterar("marca",e.target.value)}/><datalist id="marcas-bem">{(form.tipoVeiculo==="Moto"?motos:carros).map(m=><option key={m} value={m}/>)}</datalist></Field>
     <Field label="Modelo do veículo"><TextInput required minLength={2} maxLength={60} placeholder="Ex.: Corolla, CG 160" value={form.modelo} onChange={e=>alterar("modelo",e.target.value)}/></Field>
     <div className="grid grid-cols-2 gap-4"><Field label="Ano"><TextInput type="number" min="1900" max={new Date().getFullYear()+1} step="1" value={form.ano} onChange={e=>alterar("ano",e.target.value)}/></Field><Field label="Cor"><TextInput maxLength={40} value={form.cor} onChange={e=>alterar("cor",e.target.value)}/></Field></div>
     <Field label="Placa ou chassi"><TextInput maxLength={30} value={form.identificacao} onChange={e=>alterar("identificacao",e.target.value)}/></Field>
    </>}
    {form.categoria==="IMOVEL"&&<>
     <Field label="Tipo de imóvel"><Select value={form.tipoImovel} onChange={e=>alterar("tipoImovel",e.target.value)}>{["Apartamento","Casa","Terreno","Sala comercial","Galpão","Outro imóvel"].map(s=><option key={s}>{s}</option>)}</Select></Field>
     <div className="grid grid-cols-[6rem_1fr] gap-4"><Field label="Estado"><Select required value={form.estado} onChange={e=>alterar("estado",e.target.value)}><option value="">UF</option>{estados.map(s=><option key={s}>{s}</option>)}</Select></Field><Field label="Cidade"><TextInput required maxLength={100} value={form.cidade} onChange={e=>alterar("cidade",e.target.value)}/></Field></div>
     <Field label="Bairro"><TextInput maxLength={100} value={form.bairro} onChange={e=>alterar("bairro",e.target.value)}/></Field>
     <Field label="CEP"><TextInput inputMode="numeric" maxLength={9} placeholder="00000-000" value={form.cep} onChange={e=>alterar("cep",e.target.value.replace(/\D/g,"").slice(0,8).replace(/^(\d{5})(\d)/,"$1-$2"))}/></Field>
     <div className="grid grid-cols-[1fr_6rem] gap-4"><Field label="Logradouro"><TextInput maxLength={150} value={form.logradouro} onChange={e=>alterar("logradouro",e.target.value)}/></Field><Field label="Número"><TextInput maxLength={20} value={form.numero} onChange={e=>alterar("numero",e.target.value)}/></Field></div>
    </>}
    {form.categoria==="OUTROS"&&<Field label="Tipo do bem"><TextInput required minLength={2} maxLength={60} placeholder="Ex.: equipamento, máquina" value={form.tipo} onChange={e=>alterar("tipo",e.target.value)}/></Field>}
    <Field label="Condição do bem"><Select value={form.condicao} onChange={e=>alterar("condicao",e.target.value)}><option value="NOVO">Novo</option><option value="SEMINOVO">Seminovo</option><option value="USADO">Usado</option></Select></Field>
    <Field label="Descrição"><TextInput maxLength={255} value={form.descricao} onChange={e=>alterar("descricao",e.target.value)}/></Field>
    <Field label="Valor do bem"><TextInput type="number" required min="0.01" max="999999999.99" step="0.01" value={form.valor} onChange={e=>alterar("valor",e.target.value)}/></Field>
    {erro&&<Notice>{erro}</Notice>}<div className="flex flex-wrap gap-2"><Button disabled={enviando}>{enviando?"Salvando…":id?"Salvar alterações":"Cadastrar bem"}</Button>{id&&<Button type="button" variant="secondary" onClick={()=>{setId(null);setForm(inicial);}}>Cancelar</Button>}</div>
   </form></Card>
   <div className="min-w-0">{error&&<Notice>{error}</Notice>}<div className="mb-4 flex flex-wrap gap-2" aria-label="Filtrar bens por categoria">{[{id:"TODOS",nome:"Todos"},...categorias].map(c=><button type="button" key={c.id} onClick={()=>setFiltro(c.id)} aria-pressed={filtro===c.id} className={`rounded-full border px-4 py-2 text-xs ${filtro===c.id?"border-brand bg-brand-soft text-accent":"border-hairline bg-surface text-ink-muted"}`}>{c.nome}</button>)}</div>
    {loading&&<p role="status">Carregando bens…</p>}{!loading&&!bens?.length&&<Card><p className="text-sm text-ink-muted">Nenhum bem cadastrado ainda.</p></Card>}
    <div className="grid gap-4 xl:grid-cols-2">{bens?.filter(b=>filtro==="TODOS"||b.categoria===filtro).map(b=><Card key={b.id}>
     <div className="flex flex-wrap items-start justify-between gap-2"><span className="text-xs font-semibold text-accent">{categorias.find(c=>c.id===b.categoria)?.nome}</span><strong className="font-mono text-sm">{formatMoney(b.valor)}</strong></div>
     <h3 className="mt-3 text-lg font-semibold">{b.tipo}</h3><dl className="mt-4 grid grid-cols-2 gap-3 text-xs text-ink-muted">
      {b.detalhes?.marca&&<Info label="Marca / modelo" value={`${b.detalhes.marca} ${b.detalhes.modelo??""}`}/>}{b.detalhes?.ano&&<Info label="Ano / cor" value={`${b.detalhes.ano} ${b.detalhes.cor??""}`}/>}
      {b.detalhes?.identificacao&&<Info label="Placa / chassi" value={b.detalhes.identificacao}/>}{b.detalhes?.condicao&&<Info label="Condição" value={b.detalhes.condicao.toLowerCase()}/>}
      {b.detalhes?.cidade&&<Info label="Localização" value={`${b.detalhes.cidade}/${b.detalhes.estado??""} - ${b.detalhes.bairro??""}`}/>}{b.detalhes?.cep&&<Info label="CEP" value={b.detalhes.cep}/>}
     </dl>{b.descricao&&<p className="mt-4 break-words text-sm text-ink-muted">{b.descricao}</p>}<Button type="button" variant="secondary" className="mt-5" onClick={()=>iniciarEdicao(b)} aria-label={`Editar ${b.tipo}`}>Editar bem</Button>
    </Card>)}</div>
   </div>
  </div>
 </div>;
}
function Info({label,value}:{label:string;value:string}){return <div><dt>{label}</dt><dd className="mt-1 break-words font-medium text-ink">{value}</dd></div>;}
