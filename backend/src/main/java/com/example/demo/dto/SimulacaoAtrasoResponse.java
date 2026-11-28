package com.example.demo.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SimulacaoAtrasoResponse(Long parcelaId, Integer numero,
        LocalDate dataVencimento, LocalDate dataPagamentoSimulada, int diasAtraso,
        BigDecimal valorOriginal, BigDecimal multa, BigDecimal jurosMora, BigDecimal valorTotal,
        BigDecimal taxaMultaPercentual, BigDecimal taxaMoraDiariaPercentual) {}
