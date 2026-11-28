package com.example.demo.dto;
import java.math.BigDecimal;
import java.util.List;
import com.example.demo.enums.SistemaAmortizacao;
public record SimulacaoResponse(BigDecimal valorBem, BigDecimal valorEntrada, BigDecimal valorFinanciado,
    BigDecimal taxaJurosMensal,Integer prazoMeses,BigDecimal valorParcela,BigDecimal jurosTotal,BigDecimal valorTotalPago,
    SistemaAmortizacao sistemaAmortizacao,BigDecimal ultimaParcela,BigDecimal totalComEntrada,
    BigDecimal percentualFinanciado,BigDecimal taxaAnualEfetiva,List<CronogramaParcela> cronograma) {}
