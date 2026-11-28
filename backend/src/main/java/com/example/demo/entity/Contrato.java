package com.example.demo.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Contrato gerado apos a aprovacao do financiamento. Guarda uma "foto" dos
 * valores no momento da emissao, para que o contrato nao mude caso os dados
 * do financiamento sejam recalculados no futuro.
 */
@Entity
@Table(name = "contrato")
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode(of = "id")
@ToString(exclude = "financiamento")
public class Contrato {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "financiamento_id", unique = true)
    private Financiamento financiamento;

    @Column(name = "numero_contrato", nullable = false, unique = true)
    private String numeroContrato;

    @Column(name = "data_emissao", nullable = false)
    private LocalDate dataEmissao;

    @Column(name = "valor_financiado", nullable = false)
    private BigDecimal valorFinanciado;

    @Column(name = "prazo_meses", nullable = false)
    private Integer prazoMeses;

    @Column(name = "taxa_juros_mensal", nullable = false)
    private BigDecimal taxaJurosMensal;

    @Column(name = "valor_parcela", nullable = false)
    private BigDecimal valorParcela;

    @Column(name = "valor_total_pago", nullable = false)
    private BigDecimal valorTotalPago;
}
