package com.example.demo.auth;

import java.time.Instant;
import java.time.LocalDate;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Conta de acesso (separada do cadastro de clientes financeiros). */
@Entity
@Table(name = "usuarios")
@Getter @Setter @NoArgsConstructor
public class Usuario {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(nullable = false, unique = true, length = 11)
    private String cpf;

    @Column(nullable = false)
    private LocalDate dataNascimento;

    @Column(nullable = false, length = 160)
    private String senhaHash;

    @Column(length = 20)
    private String telefone;

    @Column(nullable = false)
    private Instant cadastradoEm = Instant.now();

    @Column(nullable = false)
    private int tentativasFalhas = 0;

    private Instant bloqueadoAte;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean demonstracao = false;

    @Column(nullable = false, columnDefinition = "integer default 0")
    private int versaoDemonstracao = 0;
}
