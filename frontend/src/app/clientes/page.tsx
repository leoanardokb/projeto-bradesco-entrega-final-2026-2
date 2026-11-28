"use client";
import {FormEvent,useEffect,useState} from "react";
import {consultarClienteAtual,atualizarPerfilCliente,ApiError} from "@/lib/api";
import {useAuth} from "@/components/AuthProvider";
import {formatDate,formatMoney} from "@/lib/format";
import {useAsync} from "@/lib/useAsync";
import {Button,Card,Field,PageHeader,TextInput} from "@/components/ui";
import {Notice} from "@/components/Notice";
import {CpfValue} from "@/components/CpfVisibility";
import {valorMonetarioValido} from "@/lib/validation";
export default function ClientePage(){
 const {usuario,atualizarConta}=useAuth();
 const {data:cliente,loading,error,reload}=useAsync(consultarClienteAtual);
 const [editando,setEditando]=useState(false),[enviando,setEnviando]=useState(false),[erro,setErro]=useState(""),[salvo,setSalvo]=useState(false);
 const [form,setForm]=useState({email:"",telefone:"",renda:""});
 useEffect(()=>{if(!editando)setForm({email:cliente?.email??usuario?.email??"",telefone:cliente?.telefone??usuario?.telefone??"",renda:cliente?.renda==null?"":String(cliente.renda)});},[cliente,usuario,editando]);
 async function salvar(e:FormEvent){e.preventDefault();setErro("");setSalvo(false);
  if(!valorMonetarioValido(form.renda)){setErro("Informe uma renda positiva com até duas casas decimais.");return;}
  const telefone=form.telefone.replace(/\D/g,"");if(telefone&&!/^[1-9]\d{9,10}$/.test(telefone)){setErro("Informe telefone com DDD e 10 ou 11 dígitos.");return;}
  setEnviando(true);try{await atualizarPerfilCliente({email:form.email.trim(),telefone,renda:Number(form.renda)});await atualizarConta();setEditando(false);setSalvo(true);reload();}
  catch(e){setErro(e instanceof ApiError?e.message:"Não foi possível atualizar o perfil.");}finally{setEnviando(false);}
 }
 return <div><PageHeader eyebrow="Bradesco" title="Cliente" description="Seus dados cadastrais e financeiros vinculados à sua conta."
  action={<Button type="button" onClick={()=>{setEditando(!editando);setErro("");setSalvo(false);}}>{editando?"Fechar edição":"Editar perfil"}</Button>}/>
  {error&&<Notice>{error}</Notice>}{salvo&&<p className="mb-5 text-sm text-success" role="status">Perfil atualizado com sucesso.</p>}
  <Card><h2 className="mb-6 text-lg font-semibold">Seus dados</h2>
   <dl className="grid gap-x-8 gap-y-6 text-sm sm:grid-cols-2 lg:grid-cols-3">
    <Dado label="Nome completo" value={usuario?.nome}/><div><dt className="mb-1 text-ink-muted">CPF</dt><dd><CpfValue key={usuario?.id} cpf={usuario?.cpf??""}/></dd></div>
    <Dado label="Data de nascimento" value={usuario?formatDate(usuario.dataNascimento):""}/><Dado label="E-mail" value={usuario?.email}/>
    <Dado label="Celular com DDD" value={usuario?.telefone??"Não informado"}/><Dado label="Renda mensal" value={cliente?.renda==null?"Não informada":formatMoney(cliente.renda)}/>
    <Dado label="Score de crédito" value={loading?"Carregando…":cliente?.scoreCredito==null?"Ainda não disponível":String(cliente.scoreCredito)}/>
   </dl>
  </Card>
  {editando&&<Card className="mt-6 max-w-2xl"><h2 className="mb-2 text-lg font-semibold">Editar perfil</h2>
   <p className="mb-6 text-sm text-ink-muted">Nome, CPF e data de nascimento são os dados de identificação da conta.</p>
   <form onSubmit={salvar} className="space-y-5">
    <Field label="E-mail"><TextInput type="email" required autoComplete="email" maxLength={254} value={form.email} onChange={e=>setForm({...form,email:e.target.value})}/></Field>
    <Field label="Celular com DDD"><TextInput type="tel" autoComplete="tel" maxLength={20} placeholder="(11) 99999-9999" value={form.telefone} onChange={e=>setForm({...form,telefone:e.target.value})}/></Field>
    <Field label="Renda mensal"><TextInput type="number" required min="0.01" max="999999999.99" step="0.01" value={form.renda} onChange={e=>setForm({...form,renda:e.target.value})}/></Field>
    {erro&&<Notice>{erro}</Notice>}<div className="flex flex-wrap gap-3"><Button disabled={enviando||loading}>{enviando?"Salvando…":"Salvar perfil"}</Button><Button variant="secondary" type="button" onClick={()=>setEditando(false)}>Cancelar</Button></div>
   </form>
  </Card>}
 </div>;
}
function Dado({label,value}:{label:string;value?:string}){return <div><dt className="mb-1 text-ink-muted">{label}</dt><dd className="break-words font-medium">{value||"—"}</dd></div>;}
