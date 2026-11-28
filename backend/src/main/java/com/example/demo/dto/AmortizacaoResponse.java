package com.example.demo.dto;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import com.example.demo.enums.ModalidadeAmortizacao;
public record AmortizacaoResponse(LocalDate dataReferencia,long versao,ModalidadeAmortizacao modalidade,
    BigDecimal valor,BigDecimal saldoAntes,BigDecimal saldoDepois,int parcelasAntes,int parcelasDepois,
    BigDecimal parcelaAntes,BigDecimal parcelaDepois,BigDecimal jurosAntes,BigDecimal jurosDepois,
    BigDecimal economiaJuros,BigDecimal taxaJurosMensal,List<CronogramaParcela> cronograma) {}
