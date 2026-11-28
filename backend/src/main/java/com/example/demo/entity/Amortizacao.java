package com.example.demo.entity;
import java.math.BigDecimal;
import java.time.LocalDate;
import jakarta.persistence.*;
import lombok.*;
import com.example.demo.enums.ModalidadeAmortizacao;
@Entity @Getter @Setter @NoArgsConstructor
public class Amortizacao {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) private Financiamento financiamento;
    private LocalDate data;
    @Enumerated(EnumType.STRING) private ModalidadeAmortizacao modalidade;
    private BigDecimal valor;
    private BigDecimal saldoAntes;
    private BigDecimal saldoDepois;
    private BigDecimal economiaJuros;
    private Integer parcelasAntes;
    private Integer parcelasDepois;
}
