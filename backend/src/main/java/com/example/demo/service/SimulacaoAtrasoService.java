package com.example.demo.service;

import com.example.demo.dto.*;
import com.example.demo.enums.*;
import com.example.demo.exception.*;
import com.example.demo.repository.ParcelaRepository;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SimulacaoAtrasoService {
    private final ParcelaRepository parcelas;
    private final InadimplenciaService inadimplencia;

    public SimulacaoAtrasoService(ParcelaRepository parcelas, InadimplenciaService inadimplencia) {
        this.parcelas=parcelas; this.inadimplencia=inadimplencia;
    }

    @Transactional(readOnly=true)
    public SimulacaoAtrasoResponse simular(Long id, String cpf, int dias) {
        var p=parcelas.findById(id).filter(v -> cpf.equals(v.getFinanciamento().getCliente().getCpf()))
            .orElseThrow(() -> new EntityNotFoundException("Parcela nao encontrada."));
        if (!p.isAtiva() || p.getStatus()==StatusParcela.PAGA || p.getFinanciamento().getStatus()!=StatusFinanciamento.APROVADO)
            throw new RegraNegocioException("Escolha uma parcela em aberto de um financiamento aprovado.");
        if (dias<0 || dias>3650) throw new RegraNegocioException("Informe de 0 a 3650 dias de atraso.");
        var multa=inadimplencia.calcularMulta(p,dias);
        var mora=inadimplencia.calcularJurosMora(p,dias);
        return new SimulacaoAtrasoResponse(p.getId(),p.getNumero(),p.getDataVencimento(),p.getDataVencimento().plusDays(dias),dias,
            p.getValorOriginal(),CalculoFinanceiro.moeda(multa),CalculoFinanceiro.moeda(mora),
            CalculoFinanceiro.moeda(p.getValorOriginal().add(multa).add(mora)),
            InadimplenciaService.MULTA_FIXA.multiply(new BigDecimal("100")),
            InadimplenciaService.JUROS_MORA_DIARIO.multiply(new BigDecimal("100")));
    }
}
