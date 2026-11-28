package com.example.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.entity.Bem;

public interface BemRepository extends JpaRepository<Bem, Long> {
    java.util.List<Bem> findByProprietario_IdOrderByIdAsc(Long usuarioId);
    java.util.Optional<Bem> findByIdAndProprietario_Id(Long id, Long usuarioId);
    java.util.List<Bem> findByProprietarioIsNull();
}
