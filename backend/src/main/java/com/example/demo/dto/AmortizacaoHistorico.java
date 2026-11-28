package com.example.demo.dto;
import java.math.BigDecimal;
import java.time.LocalDate;
import com.example.demo.entity.Amortizacao;
import com.example.demo.enums.ModalidadeAmortizacao;
public record AmortizacaoHistorico(Long id,LocalDate data,ModalidadeAmortizacao modalidade,BigDecimal valor,
    BigDecimal saldoAntes,BigDecimal saldoDepois,BigDecimal economiaJuros,Integer parcelasAntes,Integer parcelasDepois) {
    public static AmortizacaoHistorico de(Amortizacao a) { return new AmortizacaoHistorico(a.getId(),a.getData(),a.getModalidade(),
        a.getValor(),a.getSaldoAntes(),a.getSaldoDepois(),a.getEconomiaJuros(),a.getParcelasAntes(),a.getParcelasDepois()); }
}
