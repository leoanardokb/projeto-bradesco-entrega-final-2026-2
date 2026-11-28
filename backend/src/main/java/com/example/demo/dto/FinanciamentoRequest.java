package com.example.demo.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

/** Dados para converter uma simulacao em proposta de financiamento (item 2.4). */
public record FinanciamentoRequest(
        @NotNull(message = "Cliente e obrigatorio") @Positive(message = "Cliente invalido") Long clienteId,
        @NotNull(message = "Bem e obrigatorio") @Positive(message = "Bem invalido") Long bemId,
        @NotNull(message = "Valor de entrada e obrigatorio") @PositiveOrZero(message = "Valor de entrada nao pode ser negativo") @Digits(integer = 9, fraction = 2, message = "Entrada deve ter ate 2 casas decimais") BigDecimal valorEntrada,
        @NotNull(message = "Prazo e obrigatorio") @Min(value = 1, message = "Prazo minimo: 1 mes") @Max(value = 420, message = "Prazo maximo: 420 meses") Integer prazoMeses,
        @NotNull(message = "Taxa de juros e obrigatoria") @PositiveOrZero(message = "Taxa de juros nao pode ser negativa") @DecimalMax(value = "20.00", message = "Taxa maxima: 20% ao mes") @Digits(integer = 2, fraction = 2, message = "Taxa deve ter ate 2 casas decimais") BigDecimal taxaJurosMensal,
        com.example.demo.enums.SistemaAmortizacao sistemaAmortizacao
) {
    public FinanciamentoRequest(Long clienteId, Long bemId, BigDecimal valorEntrada, Integer prazoMeses, BigDecimal taxaJurosMensal) { this(clienteId, bemId, valorEntrada, prazoMeses, taxaJurosMensal, com.example.demo.enums.SistemaAmortizacao.PRICE); }
}
