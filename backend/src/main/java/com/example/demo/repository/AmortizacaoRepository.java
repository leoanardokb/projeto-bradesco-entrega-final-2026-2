package com.example.demo.repository;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
import com.example.demo.entity.Amortizacao;
public interface AmortizacaoRepository extends JpaRepository<Amortizacao,Long> {
    List<Amortizacao> findByFinanciamento_NumeroSolicitacaoOrderByIdDesc(UUID numero);
}
