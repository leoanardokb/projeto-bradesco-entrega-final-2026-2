export type CategoriaBem="VEICULO"|"IMOVEL"|"OUTROS";
export type SistemaAmortizacao="PRICE"|"SAC";
export type ModalidadeAmortizacao="REDUZIR_PRAZO"|"REDUZIR_PARCELA";
export type StatusFinanciamento="EM_ANALISE"|"APROVADO"|"REPROVADO"|"QUITADO";
export type StatusParcela="PENDENTE"|"PAGA"|"ATRASADA";
export interface Cliente {id:number;cpf:string;nome:string;renda:number;dataNascimento:string;scoreCredito:number|null;}
export interface ClienteRequest {cpf:string;nome:string;renda:number;dataNascimento:string;scoreCredito?:number|null;}
export interface ContaUsuario {id:number;nome:string;email:string;dataNascimento:string;cpf:string;telefone:string|null;}
export interface PerfilCliente {id:number|null;nome:string;cpf:string;email:string;dataNascimento:string;renda:number|null;scoreCredito:number|null;telefone:string|null;}
export interface DadosBem {tipoVeiculo?:string;marca?:string;modelo?:string;ano?:number;cor?:string;identificacao?:string;condicao?:string;tipoImovel?:string;estado?:string;cidade?:string;bairro?:string;cep?:string;logradouro?:string;numero?:string;}
export interface Bem {id:number;tipo:string;descricao:string|null;valor:number;categoria:CategoriaBem;detalhes:DadosBem|null;}
export interface BemRequest {tipo:string;descricao?:string;valor:number;categoria:CategoriaBem;detalhes?:DadosBem;}
export interface CronogramaParcela {numero:number;saldoInicial:number;prestacao:number;juros:number;amortizacao:number;saldoFinal:number;}
export interface SimulacaoRequest {bemId:number;valorEntrada:number;prazoMeses:number;taxaJurosMensal:number;sistemaAmortizacao?:SistemaAmortizacao;}
export interface SimulacaoResponse {valorBem:number;valorEntrada:number;valorFinanciado:number;taxaJurosMensal:number;prazoMeses:number;valorParcela:number;jurosTotal:number;valorTotalPago:number;sistemaAmortizacao:SistemaAmortizacao;ultimaParcela:number;totalComEntrada:number;percentualFinanciado:number;taxaAnualEfetiva:number;cronograma:CronogramaParcela[];}
export interface FinanciamentoRequest extends SimulacaoRequest {clienteId:number;}
export interface FinanciamentoResponse {numeroSolicitacao:string;clienteId:number;clienteNome:string;bemId:number;bemDescricao:string|null;valorBem:number;valorEntrada:number;valorFinanciado:number;prazoMeses:number;taxaJurosMensal:number;valorParcela:number;valorTotalPago:number;saldoDevedor:number;status:StatusFinanciamento;dataSolicitacao:string;dataAnalise:string|null;motivoReprovacao:string|null;sistemaAmortizacao:SistemaAmortizacao;totalParcelasPendentes:number;parcelasPagas:number;parcelasPendentes:number;parcelasAtrasadas:number;versao:number;taxaAnualEfetiva:number;}
export interface ContratoResponse {id:number;numeroContrato:string;numeroSolicitacao:string;clienteNome:string;clienteCpf:string;bemDescricao:string|null;dataEmissao:string;valorFinanciado:number;prazoMeses:number;taxaJurosMensal:number;valorParcela:number;valorTotalPago:number;}
export interface ParcelaResponse {id:number;numero:number;valorOriginal:number;valorAtualizado:number;diasAtraso:number;multa:number;jurosMora:number;dataVencimento:string;dataPagamento:string|null;status:StatusParcela;saldoInicial:number|null;juros:number|null;amortizacao:number|null;saldoFinal:number|null;valorPago:number|null;descontoAntecipacao:number|null;}
export interface PagamentoRequest {valorPago:number;}
export interface SimulacaoAtrasoResponse {parcelaId:number;numero:number;dataVencimento:string;dataPagamentoSimulada:string;diasAtraso:number;valorOriginal:number;multa:number;jurosMora:number;valorTotal:number;taxaMultaPercentual:number;taxaMoraDiariaPercentual:number;}
export interface AmortizacaoRequest {valor:number;modalidade:ModalidadeAmortizacao;versaoEsperada?:number;dataReferencia?:string;}
export interface AmortizacaoResponse {dataReferencia:string;versao:number;modalidade:ModalidadeAmortizacao;valor:number;saldoAntes:number;saldoDepois:number;parcelasAntes:number;parcelasDepois:number;parcelaAntes:number;parcelaDepois:number;jurosAntes:number;jurosDepois:number;economiaJuros:number;taxaJurosMensal:number;cronograma:CronogramaParcela[];}
export interface AmortizacaoHistorico {id:number;data:string;modalidade:ModalidadeAmortizacao;valor:number;saldoAntes:number;saldoDepois:number;economiaJuros:number;parcelasAntes:number;parcelasDepois:number;}
export interface ErrorResponse {timestamp:string;status:number;error:string;messages:string[];}
export interface CadastroContaRequest {nome:string;cpf:string;dataNascimento:string;email:string;senha:string;confirmarSenha:string;telefone?:string;}
export interface LoginContaRequest {email:string;senha:string;}
export interface LoginContaResponse {token:string;usuario:ContaUsuario;}
