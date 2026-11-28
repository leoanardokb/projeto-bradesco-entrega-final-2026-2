package com.example.demo.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.entity.Contrato;

public interface ContratoRepository extends JpaRepository<Contrato, Long> {
    Optional<Contrato> findByFinanciamento_NumeroSolicitacao(UUID numeroSolicitacao);
}
