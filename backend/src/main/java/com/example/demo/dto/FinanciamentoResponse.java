package com.example.demo.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import com.example.demo.entity.Financiamento;
import com.example.demo.enums.StatusFinanciamento;

public record FinanciamentoResponse(
        UUID numeroSolicitacao,
        Long clienteId,
        String clienteNome,
        Long bemId,
        String bemDescricao,
        BigDecimal valorBem,
        BigDecimal valorEntrada,
        BigDecimal valorFinanciado,
        Integer prazoMeses,
        BigDecimal taxaJurosMensal,
        BigDecimal valorParcela,
        BigDecimal valorTotalPago,
        BigDecimal saldoDevedor,
        StatusFinanciamento status,
        LocalDate dataSolicitacao,
        LocalDate dataAnalise,
        String motivoReprovacao,
        com.example.demo.enums.SistemaAmortizacao sistemaAmortizacao,
        BigDecimal totalParcelasPendentes,
        Integer parcelasPagas,
        Integer parcelasPendentes,
        long versao,
        BigDecimal taxaAnualEfetiva,
        Integer parcelasAtrasadas
) {
    public static FinanciamentoResponse de(Financiamento f) {
        return new FinanciamentoResponse(
                f.getNumeroSolicitacao(),
                f.getCliente().getId(),
                f.getCliente().getNome(),
                f.getBem().getId(),
                f.getBem().getDescricao(),
                f.getValorBem(),
                f.getValorEntrada(),
                f.getValorFinanciado(),
                f.getPrazoMeses(),
                f.getTaxaJurosMensal(),
                f.getValorParcela(),
                f.getValorTotalPago(),
                com.example.demo.service.CalculoFinanceiro.saldoEmData(f,com.example.demo.service.CalculoFinanceiro.hoje()),
                f.getStatus(),
                f.getDataSolicitacao(),
                f.getDataAnalise(),
                f.getMotivoReprovacao(),
                f.getSistemaAmortizacao(),
                com.example.demo.service.CalculoFinanceiro.pendentes(f).stream().map(com.example.demo.entity.Parcela::getValorOriginal).reduce(BigDecimal.ZERO,BigDecimal::add),
                (int)f.getParcelas().stream().filter(com.example.demo.entity.Parcela::isAtiva).filter(p -> p.getStatus()==com.example.demo.enums.StatusParcela.PAGA).count(),
                com.example.demo.service.CalculoFinanceiro.pendentes(f).size(),
                f.getVersao(),
                com.example.demo.service.CalculoFinanceiro.anual(f.getTaxaJurosMensal()),
                (int)com.example.demo.service.CalculoFinanceiro.pendentes(f).stream()
                    .filter(p -> p.getDataVencimento().isBefore(com.example.demo.service.CalculoFinanceiro.hoje())).count()
        );
    }
}
