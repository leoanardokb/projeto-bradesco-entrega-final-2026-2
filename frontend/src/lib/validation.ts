/** Validacoes de formulario espelhadas pelas regras da API Spring Boot. */
import type { Bem, CategoriaBem } from "./types";

export const LIMITE_VALOR = 999_999_999.99;
const padraoMoeda = /^\d+(?:\.\d{1,2})?$/;
const padraoTaxa = /^\d+(?:\.\d{1,2})?$/;

function dataLocalHoje(): Date {
  const hoje = new Date();
  return new Date(hoje.getFullYear(), hoje.getMonth(), hoje.getDate());
}

export function dataHojeISO(): string {
  const hoje = dataLocalHoje();
  return `${hoje.getFullYear()}-${String(hoje.getMonth() + 1).padStart(2, "0")}-${String(hoje.getDate()).padStart(2, "0")}`;
}

export function dataMinimaISO(): string {
  const hoje = dataLocalHoje();
  hoje.setFullYear(hoje.getFullYear() - 120);
  return `${hoje.getFullYear()}-${String(hoje.getMonth() + 1).padStart(2, "0")}-${String(hoje.getDate()).padStart(2, "0")}`;
}

export function formatarCpf(entrada: string): string {
  const digitos = entrada.replace(/\D/g, "").slice(0, 11);
  return digitos.replace(/^(\d{3})(\d)/, "$1.$2").replace(/^(\d{3})\.(\d{3})(\d)/, "$1.$2.$3").replace(/^(\d{3})\.(\d{3})\.(\d{3})(\d)/, "$1.$2.$3-$4");
}

export function cpfValido(entrada: string): boolean {
  if (!/^(?:\d{11}|\d{3}\.\d{3}\.\d{3}-\d{2})$/.test(entrada)) return false;
  const cpf = entrada.replace(/\D/g, "");
  if (/^(\d)\1{10}$/.test(cpf)) return false;
  for (let tamanho = 9; tamanho <= 10; tamanho++) {
    const soma = Array.from(cpf.slice(0, tamanho)).reduce((acc, digito, indice) => acc + Number(digito) * (tamanho + 1 - indice), 0);
    const resto = (soma * 10) % 11;
    if ((resto === 10 ? 0 : resto) !== Number(cpf[tamanho])) return false;
  }
  return true;
}

export function valorMonetarioValido(valor: string, zeroPermitido = false): boolean {
  if (!padraoMoeda.test(valor)) return false;
  const numero = Number(valor);
  return Number.isFinite(numero) && numero <= LIMITE_VALOR && (zeroPermitido ? numero >= 0 : numero >= 0.01);
}

export function validarCliente(form: { cpf: string; nome: string; renda: string; dataNascimento: string; scoreCredito: string }): string[] {
  const erros: string[] = [];
  if (!cpfValido(form.cpf)) erros.push("Informe um CPF válido, com os dígitos verificadores corretos.");
  const nome = form.nome.trim();
  if (nome.length < 3 || nome.length > 120 || (nome.match(/\p{L}/gu)?.length ?? 0) < 2 || !/^[\p{L}][\p{L}\p{M} .'-]*$/u.test(nome)) {
    erros.push("Nome deve ter de 3 a 120 caracteres e conter apenas letras e separadores usuais.");
  }
  if (!valorMonetarioValido(form.renda)) erros.push("Renda deve ser maior que zero, ter até 2 casas decimais e ser menor que R$ 1 bilhão.");
  if (!/^\d{4}-\d{2}-\d{2}$/.test(form.dataNascimento) ||
      Number.isNaN(Date.parse(`${form.dataNascimento}T12:00:00`)) ||
      form.dataNascimento < dataMinimaISO() || form.dataNascimento >= dataHojeISO()) {
    erros.push("Informe uma data de nascimento real, no passado, para idade de até 120 anos.");
  } else {
    const [ano, mes, dia] = form.dataNascimento.split("-").map(Number);
    const data = new Date(ano, mes - 1, dia);
    if (data.getFullYear() !== ano || data.getMonth() !== mes - 1 || data.getDate() !== dia) {
      erros.push("A data de nascimento informada não existe.");
    }
  }
  if (form.scoreCredito.trim() !== "" && (!/^\d+$/.test(form.scoreCredito) || Number(form.scoreCredito) > 1000)) {
    erros.push("Score de crédito deve ser um número inteiro entre 0 e 1000.");
  }
  return erros;
}

export function validarBem(form: { tipo: string; descricao: string; valor: string; categoria: CategoriaBem }): string[] {
  const erros: string[] = [];
  const tipo = form.tipo.trim();
  if (tipo.length < 2 || tipo.length > 60 || !/^[\p{L}0-9][\p{L}\p{M}0-9 /.'-]*$/u.test(tipo)) {
    erros.push("Tipo deve ter de 2 a 60 caracteres e representar o bem (ex.: Sedan, Apartamento).");
  }
  if (form.descricao.length > 255) erros.push("Descrição deve ter no máximo 255 caracteres.");
  if (!["VEICULO", "IMOVEL", "OUTROS"].includes(form.categoria)) erros.push("Selecione veículo, imóvel ou outros bens.");
  if (!valorMonetarioValido(form.valor)) erros.push("Valor do bem deve ser maior que zero, com até 2 casas decimais e menor que R$ 1 bilhão.");
  return erros;
}

export interface FormSimulacao {
  clienteId: string;
  bemId: string;
  valorEntrada: string;
  prazoMeses: string;
  taxaJurosMensal: string;
}

export function validarSimulacao(form: FormSimulacao, bem?: Bem): string[] {
  const erros: string[] = [];
  if (!/^\d+$/.test(form.clienteId) || Number(form.clienteId) <= 0) erros.push("Informe sua renda na área Cliente antes de continuar.");
  if (!/^\d+$/.test(form.bemId) || Number(form.bemId) <= 0 || !bem || bem.id !== Number(form.bemId)) erros.push("Selecione um bem cadastrado.");
  if (!valorMonetarioValido(form.valorEntrada, true)) {
    erros.push("Entrada deve ser um valor entre zero e R$ 999.999.999,99, com até 2 casas decimais.");
  } else if (bem && Number(form.valorEntrada) >= bem.valor) {
    erros.push("A entrada deve ser menor que o valor do bem.");
  }
  if (!/^\d+$/.test(form.prazoMeses) || Number(form.prazoMeses) < 1 || Number(form.prazoMeses) > 420) {
    erros.push("Prazo deve ser um número inteiro de 1 a 420 meses.");
  }
  if (!padraoTaxa.test(form.taxaJurosMensal) || Number(form.taxaJurosMensal) < 0 || Number(form.taxaJurosMensal) > 20) {
    erros.push("Taxa mensal deve estar entre 0% e 20%, com até 2 casas decimais.");
  }
  return erros;
}

export function validarPagamento(valorPago: string, valorAtualizado: number): string[] {
  if (!valorMonetarioValido(valorPago)) return ["Pagamento deve ser positivo e conter até 2 casas decimais."];
  if (Math.round(Number(valorPago) * 100) !== Math.round(valorAtualizado * 100)) {
    return ["Informe exatamente o valor atualizado da parcela, incluindo multa e juros."];
  }
  return [];
}

export interface FormCadastroConta {
  nome: string;
  cpf: string;
  dataNascimento: string;
  email: string;
  senha: string;
  confirmarSenha: string;
}

export function validarCadastroConta(form: FormCadastroConta): string[] {
  const erros: string[] = [];
  const nome = form.nome.trim().replace(/\s+/g, " ");
  if (nome.length < 3 || nome.length > 120 || nome.split(" ").length < 2 ||
      !/^[\p{L}][\p{L}\p{M} .'-]*$/u.test(nome)) {
    erros.push("Informe nome e sobrenome válidos (somente letras e separadores). ");
  }
  if (!cpfValido(form.cpf)) erros.push("Informe um CPF com dígitos verificadores válidos.");
  const data = form.dataNascimento;
  if (!/^\d{4}-\d{2}-\d{2}$/.test(data)) {
    erros.push("Informe a data de nascimento.");
  } else {
    const [ano, mes, dia] = data.split("-").map(Number);
    const d = new Date(ano, mes - 1, dia);
    const hoje = dataLocalHoje();
    const limiteMaioridade = new Date(hoje);
    limiteMaioridade.setFullYear(limiteMaioridade.getFullYear() - 18);
    if (d.getFullYear() !== ano || d.getMonth() !== mes - 1 || d.getDate() !== dia ||
        d > limiteMaioridade || data < dataMinimaISO()) {
      erros.push("A data deve ser real e a pessoa deve ter entre 18 e 120 anos.");
    }
  }
  const email = form.email.trim();
  if (email.length > 254 || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
    erros.push("Informe um e-mail válido.");
  }
  if (form.senha.length < 10 || form.senha.length > 72 || !/[\p{L}]/u.test(form.senha) || !/\d/.test(form.senha)) {
    erros.push("A senha deve ter de 10 a 72 caracteres, incluindo letras e números.");
  }
  if (form.senha !== form.confirmarSenha) erros.push("As senhas digitadas não coincidem.");
  return erros;
}

export function validarLoginConta(email: string, senha: string): string[] {
  const erros: string[] = [];
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) erros.push("Informe um e-mail válido.");
  if (!senha) erros.push("Informe sua senha.");
  return erros;
}
