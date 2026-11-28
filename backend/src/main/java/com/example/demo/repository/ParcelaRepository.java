package com.example.demo.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.entity.Financiamento;
import com.example.demo.entity.Parcela;
import com.example.demo.enums.StatusParcela;

public interface ParcelaRepository extends JpaRepository<Parcela, Long> {
    @org.springframework.data.jpa.repository.Query("select p.financiamento.numeroSolicitacao from Parcela p where p.id = :id")
    java.util.Optional<UUID> numeroDoFinanciamento(@org.springframework.data.repository.query.Param("id") Long id);

    @Override
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths={"financiamento"})
    java.util.Optional<Parcela> findById(Long id);

    List<Parcela> findByFinanciamentoAndStatus(Financiamento financiamento, StatusParcela status);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths={"financiamento"})
    List<Parcela> findByFinanciamento_NumeroSolicitacaoOrderByNumeroAsc(UUID numeroSolicitacao);

    List<Parcela> findByStatusAndDataVencimentoBefore(StatusParcela status, LocalDate data);

    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("""
        update Parcela p set p.status = :atrasada
        where p.status = :pendente and p.dataVencimento < :referencia
          and (p.ativa is null or p.ativa = true)
        """)
    int marcarAtrasadas(@org.springframework.data.repository.query.Param("referencia") LocalDate referencia,
                       @org.springframework.data.repository.query.Param("pendente") StatusParcela pendente,
                       @org.springframework.data.repository.query.Param("atrasada") StatusParcela atrasada);

    boolean existsByIdAndFinanciamento_Cliente_Cpf(Long id, String cpf);
}
