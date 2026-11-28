package com.example.demo.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.example.demo.entity.Financiamento;

/**
 * Regras de aprovacao automatica (item 2.5 da especificacao):
 * - Renda deve ser maior que 3x a parcela.
 * - Cliente deve ter mais de 18 anos.
 * - Percentual financiado nao pode ultrapassar 90% do valor do bem.
 * - Score inferior a 600 resulta em reprovacao automatica.
 */
@Service
public class AprovacaoService {

    private static final int IDADE_MINIMA = 18;
    private static final int SCORE_MINIMO = 600;
    private static final BigDecimal MULTIPLO_RENDA_MINIMO = BigDecimal.valueOf(3);
    private static final BigDecimal PERCENTUAL_MAXIMO_FINANCIADO = BigDecimal.valueOf(0.90);

    public ResultadoAnalise analisar(Financiamento financiamento) {
        List<String> motivos = new ArrayList<>();

        if (!validarIdade(financiamento.getCliente().getDataNascimento())) {
            motivos.add("Cliente deve ter mais de 18 anos.");
        }
        if (!validarScore(financiamento.getCliente().getScoreCredito())) {
            motivos.add("Score de credito inferior a " + SCORE_MINIMO + ".");
        }
        if (!validarRenda(financiamento.getCliente().getRenda(), CalculoFinanceiro.cronograma(financiamento.getValorFinanciado(), financiamento.getPrazoMeses(), financiamento.getTaxaJurosMensal(), financiamento.getSistemaAmortizacao()).stream().map(com.example.demo.dto.CronogramaParcela::prestacao).max(BigDecimal::compareTo).orElseThrow())) {
            motivos.add("Renda deve ser maior que 3 vezes o valor da parcela.");
        }
        if (!validarPercentualFinanciado(financiamento.getValorFinanciado(), financiamento.getValorBem())) {
            motivos.add("Percentual financiado ultrapassa 90% do valor do bem.");
        }

        return motivos.isEmpty() ? ResultadoAnalise.criarAprovado() : ResultadoAnalise.reprovado(motivos);
    }

    private boolean validarIdade(LocalDate dataNascimento) {
        return Period.between(dataNascimento, LocalDate.now()).getYears() >= IDADE_MINIMA;
    }

    private boolean validarScore(Integer score) {
        return score != null && score >= SCORE_MINIMO;
    }

    private boolean validarRenda(BigDecimal renda, BigDecimal valorParcela) {
        return renda.compareTo(valorParcela.multiply(MULTIPLO_RENDA_MINIMO)) > 0;
    }

    private boolean validarPercentualFinanciado(BigDecimal valorFinanciado, BigDecimal valorBem) {
        BigDecimal maximoFinanciavel = valorBem.multiply(PERCENTUAL_MAXIMO_FINANCIADO);
        return valorFinanciado.compareTo(maximoFinanciavel) <= 0;
    }
}
