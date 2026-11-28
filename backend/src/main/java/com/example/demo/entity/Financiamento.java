package com.example.demo.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.example.demo.enums.StatusFinanciamento;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.UuidGenerator;

/**
 * Solicitacao/proposta de financiamento.
 *
 * O identificador e o proprio "numero de solicitacao" (UUID). Diferente do
 * codigo original, o UUID e gerado pelo Hibernate (@UuidGenerator) somente
 * no INSERT, e nao no construtor do campo: inicializar o @Id no construtor
 * fazia o Spring Data achar que a entidade ja existia (o id nunca era nulo)
 * e tentar um MERGE em vez de um PERSIST em toda entidade nova.
 */
@Entity
@Table(name = "financiamento")
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode(of = "numeroSolicitacao")
@ToString(exclude = {"parcelas", "contrato"})
public class Financiamento {

    @Id
    @GeneratedValue
    @UuidGenerator
    @Column(name = "numero_solicitacao", updatable = false, nullable = false)
    private UUID numeroSolicitacao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bem_id")
    private Bem bem;

    @Column(name = "valor_bem", nullable = false)
    private BigDecimal valorBem;

    @Column(name = "valor_entrada", nullable = false)
    private BigDecimal valorEntrada;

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

    /** Soma do valor original das parcelas ainda nao pagas (pendentes + atrasadas). */
    @Column(name = "saldo_devedor", nullable = false)
    private BigDecimal saldoDevedor;

    @Enumerated(EnumType.STRING)
    private com.example.demo.enums.SistemaAmortizacao sistemaAmortizacao;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean exemploDemonstracao = false;

    @jakarta.persistence.Version
    @Column(columnDefinition="bigint default 0")
    private long versao;

    public com.example.demo.enums.SistemaAmortizacao getSistemaAmortizacao() {
        return sistemaAmortizacao == null ? com.example.demo.enums.SistemaAmortizacao.PRICE : sistemaAmortizacao;
    }

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusFinanciamento status;

    @Column(name = "data_solicitacao", nullable = false)
    private LocalDate dataSolicitacao;

    @Column(name = "data_analise")
    private LocalDate dataAnalise;

    @Column(name = "motivo_reprovacao")
    private String motivoReprovacao;

    @OneToOne(mappedBy = "financiamento", cascade = CascadeType.ALL, orphanRemoval = true)
    private Contrato contrato;

    @OneToMany(mappedBy = "financiamento", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("numero ASC")
    private List<Parcela> parcelas = new ArrayList<>();
}
