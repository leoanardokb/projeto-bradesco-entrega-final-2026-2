import type {
  Bem,
  CadastroContaRequest,
  ContaUsuario,
  LoginContaRequest,
  LoginContaResponse,
  BemRequest,
  Cliente,
  PerfilCliente,
  ContratoResponse,
  ErrorResponse,
  FinanciamentoRequest,
  FinanciamentoResponse,
  PagamentoRequest,
  ParcelaResponse,
  SimulacaoRequest,
  SimulacaoResponse,
} from "./types";

const API_URL = (process.env.NEXT_PUBLIC_API_URL ?? "").replace(/\/+$/, "");

/** Erro de negocio/validacao vindo da API, com as mensagens ja extraidas. */
export class ApiError extends Error {
  status: number;
  messages: string[];

  constructor(status: number, messages: string[]) {
    super(messages.join(" "));
    this.status = status;
    this.messages = messages;
  }
}

const STORAGE_KEY = "razao.auth.token";

export function obterTokenLocal(): string | null {
  if (typeof window === "undefined") return null;
  try { return window.sessionStorage.getItem(STORAGE_KEY); } catch { return null; }
}

export function guardarTokenLocal(token: string): void {
  if (typeof window !== "undefined") window.sessionStorage.setItem(STORAGE_KEY, token);
}

export function apagarTokenLocal(): void {
  if (typeof window !== "undefined") {
    window.sessionStorage.removeItem(STORAGE_KEY);
    window.dispatchEvent(new Event("razao:auth-expired"));
  }
}

async function request<T>(path: string, init?: RequestInit, tipo: "json" | "blob" = "json"): Promise<T> {
  const token = obterTokenLocal();
  let response: Response;
  try {
    response = await fetch(`${API_URL}${path}`, {
      ...init,
      headers: {
        "Content-Type": "application/json",
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...init?.headers,
      },
      cache: "no-store",
    });
  } catch {
    throw new ApiError(0, [
      `Não foi possível conectar à API em ${API_URL || "esta origem"}. Confira se o Spring Boot está rodando.`,
    ]);
  }

  if (response.status === 401 && token === obterTokenLocal() && !["/api/auth/login", "/api/auth/register"].includes(path)) {
    apagarTokenLocal();
  }
  if (!response.ok) {
    let messages = [`Erro ${response.status} ao chamar ${path}.`];
    try {
      const body = (await response.json()) as ErrorResponse;
      if (body.messages?.length) messages = body.messages;
    } catch {
      // corpo nao veio em JSON, mantem mensagem padrao
    }
    throw new ApiError(response.status, messages);
  }

  if (response.status === 204) return undefined as T;
  return (tipo === "blob" ? await response.blob() : await response.json()) as T;
}

// Autenticacao: o servidor confere senha, registro e expiracao do token.
export const cadastrarConta = (body: CadastroContaRequest) =>
  request<ContaUsuario>("/api/auth/register", { method: "POST", body: JSON.stringify(body) });
export const entrarConta = (body: LoginContaRequest) =>
  request<LoginContaResponse>("/api/auth/login", { method: "POST", body: JSON.stringify(body) });
export const consultarConta = () => request<ContaUsuario>("/api/auth/me");
export const sairConta = () => request<void>("/api/auth/logout", { method: "POST" });

// Cliente da sessao atual
export const listarClientes = () => request<Cliente[]>("/api/clientes");
export const consultarClienteAtual = () => request<PerfilCliente>("/api/clientes/me");
export const salvarRendaCliente = (renda: number) =>
  request<PerfilCliente>("/api/clientes/me", { method: "PUT", body: JSON.stringify({ renda }) });

// Bens
export const listarBens = () => request<Bem[]>("/api/bens");
export const criarBem = (body: BemRequest) =>
  request<Bem>("/api/bens", { method: "POST", body: JSON.stringify(body) });

// Simulacao
export const simular = (body: SimulacaoRequest) =>
  request<SimulacaoResponse>("/api/simulacoes", { method: "POST", body: JSON.stringify(body) });

// Financiamentos
export const listarFinanciamentos = () => request<FinanciamentoResponse[]>("/api/financiamentos");
export const buscarFinanciamento = (numero: string) =>
  request<FinanciamentoResponse>(`/api/financiamentos/${numero}`);
export const solicitarFinanciamento = (body: FinanciamentoRequest) =>
  request<FinanciamentoResponse>("/api/financiamentos", { method: "POST", body: JSON.stringify(body) });
export const buscarContrato = (numero: string) =>
  request<ContratoResponse>(`/api/financiamentos/${numero}/contrato`);

// Parcelas
export const listarParcelas = (numeroSolicitacao: string) =>
  request<ParcelaResponse[]>(`/api/financiamentos/${numeroSolicitacao}/parcelas`);
export const pagarParcela = (id: number, body: PagamentoRequest) =>
  request<ParcelaResponse>(`/api/parcelas/${id}/pagamentos`, {
    method: "POST",
    body: JSON.stringify(body),
  });

export const atualizarPerfilCliente = (body: {email:string;renda:number;telefone:string}) => request<import("./types").PerfilCliente>("/api/clientes/me/perfil", {method:"PUT",body:JSON.stringify(body)});
export const editarBem = (id:number, body:BemRequest) => request<Bem>(`/api/bens/${id}`, {method:"PUT",body:JSON.stringify(body)});
export const obterMinutaPDF = (numero:string) => request<Blob>(`/api/financiamentos/${numero}/contrato/pdf`,undefined,"blob");
export const obterBoletoPDF = (parcelaId:number, signal?:AbortSignal) => request<Blob>(`/api/parcelas/${parcelaId}/boleto/pdf`,{signal},"blob");
export const simularAmortizacao = (numero:string, body:import("./types").AmortizacaoRequest) => request<import("./types").AmortizacaoResponse>(`/api/financiamentos/${numero}/amortizacoes/simular`,{method:"POST",body:JSON.stringify(body)});
export const confirmarAmortizacao = (numero:string, body:import("./types").AmortizacaoRequest) => request<import("./types").AmortizacaoResponse>(`/api/financiamentos/${numero}/amortizacoes`,{method:"POST",body:JSON.stringify(body)});
export const listarAmortizacoes = (numero:string) => request<import("./types").AmortizacaoHistorico[]>(`/api/financiamentos/${numero}/amortizacoes`);
export const simularAtrasoParcela = (id:number, diasAtraso:number) => request<import("./types").SimulacaoAtrasoResponse>(`/api/parcelas/${id}/simulacao-atraso`,{method:"POST",body:JSON.stringify({diasAtraso})});
