package com.example.demo.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.example.demo.enums.StatusParcela;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = "parcela")
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode(of = "id")
@ToString(exclude = "financiamento")
public class Parcela {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "financiamento_id")
    private Financiamento financiamento;

    @Column(nullable = false)
    private Integer numero;

    @Column(name = "valor_original", nullable = false)
    private BigDecimal valorOriginal;

    @Column(name = "data_vencimento", nullable = false)
    private LocalDate dataVencimento;

    @Column(name = "data_pagamento")
    private LocalDate dataPagamento;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusParcela status;

    private BigDecimal saldoInicial;
    private BigDecimal juros;
    private BigDecimal amortizacao;
    private BigDecimal saldoFinal;
    private BigDecimal valorPago;
    private BigDecimal descontoAntecipacao;
    private Boolean ativa = true;

    public boolean isAtiva() { return !Boolean.FALSE.equals(ativa); }
}
