package com.example.demo.repository;

import java.util.UUID;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import com.example.demo.entity.Financiamento;

public interface FinanciamentoRepository extends JpaRepository<Financiamento, UUID> {
    interface CandidatoDemonstracao {
        UUID getNumero();
        java.time.LocalDate getEmissao();
    }

    @org.springframework.data.jpa.repository.Query("""
        select f.numeroSolicitacao as numero, c.dataEmissao as emissao
        from Financiamento f join f.bem b join f.contrato c
        where f.cliente.cpf = :cpf and b.proprietario.id = :usuarioId
          and b.tipo = 'Fit' and b.descricao = 'Honda Fit - exemplo com parcela em atraso'
          and c.prazoMeses = 12 and c.valorFinanciado = 25000 and c.taxaJurosMensal = 1.50
        order by c.dataEmissao
        """)
    List<CandidatoDemonstracao> candidatosLegadosDemonstracao(
        @org.springframework.data.repository.query.Param("cpf") String cpf,
        @org.springframework.data.repository.query.Param("usuarioId") Long usuarioId);

    @org.springframework.data.jpa.repository.Query("select f.numeroSolicitacao from Financiamento f where f.cliente.cpf = :cpf and f.exemploDemonstracao = true")
    List<UUID> exemplosDoCliente(@org.springframework.data.repository.query.Param("cpf") String cpf);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_FORCE_INCREMENT)
    @org.springframework.data.jpa.repository.Query("select f from Financiamento f where f.numeroSolicitacao = :numero")
    Optional<Financiamento> bloquearParaRestaurarExemplo(@org.springframework.data.repository.query.Param("numero") UUID numero);

    @org.springframework.data.jpa.repository.Query("select distinct f.cliente.cpf from Financiamento f where f.bem.id = :bemId")
    List<String> cpfsQueUtilizaramBem(@org.springframework.data.repository.query.Param("bemId") Long bemId);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select f from Financiamento f where f.numeroSolicitacao = :numero")
    Optional<Financiamento> bloquear(@org.springframework.data.repository.query.Param("numero") UUID numero);
    @EntityGraph(attributePaths = {"cliente", "bem", "contrato", "parcelas"})
    List<Financiamento> findByCliente_Cpf(String cpf);

    @EntityGraph(attributePaths = {"cliente", "bem", "contrato", "parcelas"})
    Optional<Financiamento> findByNumeroSolicitacaoAndCliente_Cpf(UUID numeroSolicitacao, String cpf);
}
