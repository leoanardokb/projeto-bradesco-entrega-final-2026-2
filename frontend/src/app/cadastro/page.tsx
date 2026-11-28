"use client";

import Link from "next/link";
import { FormEvent, useState } from "react";
import { useRouter } from "next/navigation";
import { cadastrarConta, ApiError } from "@/lib/api";
import { dataMinimaISO, formatarCpf, validarCadastroConta } from "@/lib/validation";
import { Button, Card, Field, TextInput } from "@/components/ui";
import { Notice } from "@/components/Notice";
import { CpfInput } from "@/components/CpfVisibility";

const inicial = { nome: "", cpf: "", email: "", dataNascimento: "", senha: "", confirmarSenha: "", telefone: "" };

export default function CadastroPage() {
  const router = useRouter();
  const [form, setForm] = useState(inicial);
  const [enviando, setEnviando] = useState(false);
  const [erro, setErro] = useState("");
  const [mostrar, setMostrar] = useState(false);

  function alterar(campo: keyof typeof inicial, valor: string) {
    setErro("");
    setForm((atual) => ({ ...atual, [campo]: valor }));
  }

  async function enviar(e: FormEvent) {
    e.preventDefault();
    const erros = validarCadastroConta(form);
    if (erros.length) { setErro(erros.join(" ")); return; }
    setEnviando(true);
    setErro("");
    try {
      await cadastrarConta({
        nome: form.nome.trim().replace(/\s+/g, " "),
        cpf: form.cpf.replace(/\D/g, ""),
        email: form.email.trim().toLowerCase(),
        dataNascimento: form.dataNascimento,
        senha: form.senha,
        confirmarSenha: form.confirmarSenha,
        telefone: form.telefone.replace(/\D/g,""),
      });
      router.push("/login/?cadastro=sucesso");
    } catch (e) {
      setErro(e instanceof ApiError ? e.messages.join(" ") : "Não foi possível concluir o cadastro.");
    } finally { setEnviando(false); }
  }

  const hoje = new Date();
  const maioridade = new Date(hoje.getFullYear() - 18, hoje.getMonth(), hoje.getDate());
  const maxData = `${maioridade.getFullYear()}-${String(maioridade.getMonth() + 1).padStart(2, "0")}-${String(maioridade.getDate()).padStart(2, "0")}`;

  return (
    <div className="mx-auto max-w-2xl pt-2 sm:pt-10">
      <div className="mb-7 text-center">
        <p className="text-sm font-semibold text-accent">BRADESCO · CRIAR CONTA</p>
        <h1 className="mt-2 font-display text-3xl font-semibold tracking-tight sm:text-4xl">Comece seu cadastro</h1>
        <p className="mt-3 text-sm text-ink-muted">Informe seus dados corretamente para poder entrar no sistema.</p>
      </div>
      <Card className="p-6 sm:p-10">
        <form className="space-y-5" onSubmit={enviar}>
          <Field label="Nome completo">
            <TextInput required autoComplete="name" minLength={3} maxLength={120} placeholder="Nome e sobrenome" value={form.nome} onChange={(e) => alterar("nome", e.target.value)} />
          </Field>
          <div className="grid gap-5 sm:grid-cols-2">
            <Field label="CPF">
              <CpfInput required maxLength={14} placeholder="000.000.000-00" value={form.cpf} onChange={(e) => alterar("cpf", formatarCpf(e.target.value))} />
            </Field>
            <Field label="Data de nascimento" hint="É necessário ter 18 anos ou mais.">
              <TextInput required type="date" min={dataMinimaISO()} max={maxData} value={form.dataNascimento} onChange={(e) => alterar("dataNascimento", e.target.value)} />
            </Field>
          </div>
          <Field label="E-mail" hint="Este será seu identificador para entrar na conta.">
            <TextInput required type="email" autoComplete="email" maxLength={254} placeholder="voce@exemplo.com" value={form.email} onChange={(e) => alterar("email", e.target.value)} />
          </Field>
          <Field label="Celular com DDD" hint="Opcional; pode ser atualizado no perfil.">
            <TextInput type="tel" autoComplete="tel" maxLength={20} placeholder="(11) 99999-9999" value={form.telefone} onChange={e=>alterar("telefone",e.target.value)} />
          </Field>
          <div className="grid gap-5 sm:grid-cols-2">
            <Field label="Senha" hint="10 a 72 caracteres, com letras e números.">
              <TextInput required minLength={10} maxLength={72} autoComplete="new-password" type={mostrar ? "text" : "password"} value={form.senha} onChange={(e) => alterar("senha", e.target.value)} />
            </Field>
            <Field label="Confirme a senha">
              <TextInput required autoComplete="new-password" type={mostrar ? "text" : "password"} value={form.confirmarSenha} onChange={(e) => alterar("confirmarSenha", e.target.value)} />
            </Field>
          </div>
          <label className="flex items-center gap-2 text-sm text-ink-muted"><input type="checkbox" checked={mostrar} onChange={(e) => setMostrar(e.target.checked)} />Mostrar senhas</label>
          <p className="text-xs text-ink-muted">O sistema verifica formato, CPF, maioridade e duplicidade. A identidade e a titularidade do e-mail não são confirmadas externamente.</p>
          {erro && <div role="alert"><Notice>{erro}</Notice></div>}
          <Button type="submit" className="w-full" disabled={enviando}>{enviando ? "Criando conta…" : "Criar conta"}</Button>
        </form>
        <p className="mt-7 text-center text-sm text-ink-muted">Já tem uma conta? <Link href="/login/" className="font-semibold text-accent underline underline-offset-4 hover:text-ink">Entre aqui</Link></p>
      </Card>
    </div>
  );
}
