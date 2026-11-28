package com.example.demo.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import com.example.demo.entity.Contrato;

public record ContratoResponse(
        Long id,
        String numeroContrato,
        UUID numeroSolicitacao,
        String clienteNome,
        String clienteCpf,
        String bemDescricao,
        LocalDate dataEmissao,
        BigDecimal valorFinanciado,
        Integer prazoMeses,
        BigDecimal taxaJurosMensal,
        BigDecimal valorParcela,
        BigDecimal valorTotalPago
) {
    public static ContratoResponse de(Contrato c) {
        var financiamento = c.getFinanciamento();
        return new ContratoResponse(
                c.getId(),
                c.getNumeroContrato(),
                financiamento.getNumeroSolicitacao(),
                financiamento.getCliente().getNome(),
                financiamento.getCliente().getCpf(),
                financiamento.getBem().getDescricao(),
                c.getDataEmissao(),
                c.getValorFinanciado(),
                c.getPrazoMeses(),
                c.getTaxaJurosMensal(),
                c.getValorParcela(),
                c.getValorTotalPago()
        );
    }
}
