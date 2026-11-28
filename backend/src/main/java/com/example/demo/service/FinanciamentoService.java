package com.example.demo.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.dto.FinanciamentoRequest;
import com.example.demo.dto.SimulacaoResponse;
import com.example.demo.entity.Bem;
import com.example.demo.entity.Cliente;
import com.example.demo.entity.Contrato;
import com.example.demo.entity.Financiamento;
import com.example.demo.entity.Parcela;
import com.example.demo.enums.StatusFinanciamento;
import com.example.demo.enums.StatusParcela;
import com.example.demo.exception.EntityNotFoundException;
import com.example.demo.repository.BemRepository;
import com.example.demo.repository.ClienteRepository;
import com.example.demo.repository.FinanciamentoRepository;

/**
 * Orquestra o ciclo de vida do financiamento: solicitacao (2.4), analise
 * automatica (2.5), geracao de contrato (2.6) e geracao das parcelas (2.7).
 */
@Service
public class FinanciamentoService {

    private final FinanciamentoRepository financiamentoRepository;
    private final ClienteRepository clienteRepository;
    private final BemRepository bemRepository;
    private final SimulacaoService simulacaoService;
    private final AprovacaoService aprovacaoService;

    public FinanciamentoService(FinanciamentoRepository financiamentoRepository,
                                 ClienteRepository clienteRepository,
                                 BemRepository bemRepository,
                                 SimulacaoService simulacaoService,
                                 AprovacaoService aprovacaoService) {
        this.financiamentoRepository = financiamentoRepository;
        this.clienteRepository = clienteRepository;
        this.bemRepository = bemRepository;
        this.simulacaoService = simulacaoService;
        this.aprovacaoService = aprovacaoService;
    }

    /**
     * Converte uma simulacao em proposta de financiamento: gera o numero de
     * solicitacao, define status "EM_ANALISE" e, em seguida, dispara a
     * analise automatica (2.5), que pode gerar contrato + parcelas (2.6/2.7)
     * se aprovado.
     */
    @Transactional
    public Financiamento solicitar(FinanciamentoRequest request, com.example.demo.auth.UsuarioResponse usuario) {
        Cliente cliente = clienteRepository.findById(request.clienteId()).filter(c -> usuario.cpf().equals(c.getCpf()))
                .orElseThrow(() -> new EntityNotFoundException("Cliente nao encontrado: " + request.clienteId()));
        Bem bem = bemRepository.findByIdAndProprietario_Id(request.bemId(), usuario.id())
                .orElseThrow(() -> new EntityNotFoundException("Bem nao encontrado."));

        SimulacaoResponse simulacao = simulacaoService.simular(
                bem.getValor(), request.valorEntrada(), request.prazoMeses(), request.taxaJurosMensal(), request.sistemaAmortizacao());

        Financiamento financiamento = new Financiamento();
        financiamento.setCliente(cliente);
        financiamento.setBem(bem);
        financiamento.setValorBem(simulacao.valorBem());
        financiamento.setValorEntrada(simulacao.valorEntrada());
        financiamento.setValorFinanciado(simulacao.valorFinanciado());
        financiamento.setPrazoMeses(simulacao.prazoMeses());
        financiamento.setTaxaJurosMensal(simulacao.taxaJurosMensal());
        financiamento.setSistemaAmortizacao(simulacao.sistemaAmortizacao());
        financiamento.setValorParcela(simulacao.valorParcela());
        financiamento.setValorTotalPago(simulacao.valorTotalPago());
        financiamento.setSaldoDevedor(simulacao.valorTotalPago());
        financiamento.setStatus(StatusFinanciamento.EM_ANALISE);
        financiamento.setDataSolicitacao(CalculoFinanceiro.hoje());

        financiamento = financiamentoRepository.save(financiamento);

        return processarAnalise(financiamento);
    }

    /** Executa a analise automatica (2.5) e, se aprovado, gera contrato e parcelas. */
    @Transactional
    public Financiamento processarAnalise(Financiamento financiamento) {
        ResultadoAnalise resultado = aprovacaoService.analisar(financiamento);
        financiamento.setDataAnalise(CalculoFinanceiro.hoje());

        if (resultado.aprovado()) {
            financiamento.setStatus(StatusFinanciamento.APROVADO);
            financiamento.setMotivoReprovacao(null);
            gerarContrato(financiamento);
            gerarParcelas(financiamento);
        } else {
            financiamento.setStatus(StatusFinanciamento.REPROVADO);
            financiamento.setMotivoReprovacao(String.join(" ", resultado.motivos()));
        }

        return financiamentoRepository.save(financiamento);
    }

    private void gerarContrato(Financiamento financiamento) {
        Contrato contrato = new Contrato();
        contrato.setFinanciamento(financiamento);
        contrato.setNumeroContrato(gerarNumeroContrato(financiamento.getNumeroSolicitacao()));
        contrato.setDataEmissao(CalculoFinanceiro.hoje());
        contrato.setValorFinanciado(financiamento.getValorFinanciado());
        contrato.setPrazoMeses(financiamento.getPrazoMeses());
        contrato.setTaxaJurosMensal(financiamento.getTaxaJurosMensal());
        contrato.setValorParcela(financiamento.getValorParcela());
        contrato.setValorTotalPago(financiamento.getValorTotalPago());

        financiamento.setContrato(contrato);
    }

    private String gerarNumeroContrato(UUID numeroSolicitacao) {
        return "CTR-" + numeroSolicitacao.toString().substring(0, 8).toUpperCase();
    }

    /** Gera as parcelas mensais do financiamento aprovado (2.7). */
    private void gerarParcelas(Financiamento financiamento) {
        List<Parcela> parcelas = new ArrayList<>();
        LocalDate primeiroVencimento = financiamento.getDataAnalise().plusMonths(1);

        var plano = CalculoFinanceiro.cronograma(financiamento.getValorFinanciado(), financiamento.getPrazoMeses(),
            financiamento.getTaxaJurosMensal(), financiamento.getSistemaAmortizacao());
        for (int numero = 1; numero <= plano.size(); numero++) {
            var linha = plano.get(numero-1);
            Parcela parcela = new Parcela();
            parcela.setFinanciamento(financiamento);
            parcela.setNumero(numero);
            parcela.setValorOriginal(linha.prestacao());
            parcela.setSaldoInicial(linha.saldoInicial()); parcela.setJuros(linha.juros());
            parcela.setAmortizacao(linha.amortizacao()); parcela.setSaldoFinal(linha.saldoFinal());
            parcela.setDataVencimento(financiamento.getDataAnalise().plusMonths(numero));
            parcela.setStatus(StatusParcela.PENDENTE);
            parcelas.add(parcela);
        }

        financiamento.getParcelas().clear();
        financiamento.getParcelas().addAll(parcelas);
        financiamento.setSaldoDevedor(financiamento.getValorFinanciado());
    }

    public Financiamento buscarPorNumero(UUID numeroSolicitacao) {
        return financiamentoRepository.findById(numeroSolicitacao)
                .orElseThrow(() -> new EntityNotFoundException("Financiamento nao encontrado: " + numeroSolicitacao));
    }

    public List<Financiamento> listarTodos() {
        return financiamentoRepository.findAll();
    }

    public List<Financiamento> listarDoCliente(String cpf) {
        return financiamentoRepository.findByCliente_Cpf(cpf);
    }

    public Financiamento buscarDoCliente(UUID numeroSolicitacao, String cpf) {
        return financiamentoRepository.findByNumeroSolicitacaoAndCliente_Cpf(numeroSolicitacao, cpf)
                .orElseThrow(() -> new EntityNotFoundException("Financiamento nao encontrado."));
    }
}
