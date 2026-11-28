package com.example.demo.dto;
import java.math.BigDecimal;
public record CronogramaParcela(int numero, BigDecimal saldoInicial, BigDecimal prestacao,
        BigDecimal juros, BigDecimal amortizacao, BigDecimal saldoFinal) {}
