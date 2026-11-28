package com.example.demo.entity;

import java.math.BigDecimal;

import com.example.demo.enums.CategoriaBem;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "bem")
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode(of = "id")
public class Bem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String tipo;

    private String descricao;

    @Column(nullable = false)
    private BigDecimal valor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CategoriaBem categoria;

    @jakarta.persistence.ManyToOne(fetch = jakarta.persistence.FetchType.LAZY)
    @jakarta.persistence.JoinColumn(name = "proprietario_id")
    private com.example.demo.auth.Usuario proprietario;

    // TEXT funciona no H2 e no PostgreSQL sem depender de Large Objects/OID.
    @Column(columnDefinition = "text")
    private String detalhesJson;

    public com.example.demo.dto.DadosBem getDetalhes() {
        if (detalhesJson == null || detalhesJson.isBlank()) return null;
        try { return new tools.jackson.databind.ObjectMapper().readValue(detalhesJson, com.example.demo.dto.DadosBem.class); }
        catch (Exception e) { throw new IllegalStateException("Detalhes do bem invalidos", e); }
    }
    public void setDetalhes(com.example.demo.dto.DadosBem detalhes) {
        detalhesJson = detalhes == null ? null : new tools.jackson.databind.ObjectMapper().writeValueAsString(detalhes);
    }
}
