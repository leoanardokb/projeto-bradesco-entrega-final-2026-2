package com.example.demo.dto;
import java.math.BigDecimal;
import java.time.LocalDate;
import com.example.demo.entity.Parcela;
import com.example.demo.enums.StatusParcela;
public record ParcelaResponse(Long id,Integer numero,BigDecimal valorOriginal,BigDecimal valorAtualizado,
    Long diasAtraso,BigDecimal multa,BigDecimal jurosMora,LocalDate dataVencimento,LocalDate dataPagamento,StatusParcela status,
    BigDecimal saldoInicial,BigDecimal juros,BigDecimal amortizacao,BigDecimal saldoFinal,BigDecimal valorPago,BigDecimal descontoAntecipacao) {
    public static ParcelaResponse de(Parcela p,BigDecimal atualizado,long dias,BigDecimal multa,BigDecimal mora) {
        return new ParcelaResponse(p.getId(),p.getNumero(),p.getValorOriginal(),atualizado,dias,multa,mora,
            p.getDataVencimento(),p.getDataPagamento(),p.getStatus(),p.getSaldoInicial(),p.getJuros(),p.getAmortizacao(),
            p.getSaldoFinal(),p.getValorPago(),p.getDescontoAntecipacao());
    }
}
