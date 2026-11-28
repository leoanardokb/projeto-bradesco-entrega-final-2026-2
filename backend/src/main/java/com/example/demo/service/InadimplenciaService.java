package com.example.demo.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.entity.Parcela;
import com.example.demo.enums.StatusParcela;
import com.example.demo.repository.ParcelaRepository;

/**
 * Controle de inadimplencia (item 2.9): identifica parcelas vencidas,
 * calcula dias em atraso, multa fixa e juros de mora acumulados.
 */
@Service
public class InadimplenciaService {

    /** Multa fixa aplicada apos o primeiro dia de atraso. */
    static final BigDecimal MULTA_FIXA = new BigDecimal("0.02");

    /** Juros de mora ao dia, acumulados ate a data do pagamento. */
    static final BigDecimal JUROS_MORA_DIARIO = new BigDecimal("0.00033");

    private static final int ESCALA = 2;

    private final ParcelaRepository parcelaRepository;

    public InadimplenciaService(ParcelaRepository parcelaRepository) {
        this.parcelaRepository = parcelaRepository;
    }

    public long diasAtraso(Parcela parcela, LocalDate referencia) {
        if (parcela.getStatus() == StatusParcela.PAGA && parcela.getDataPagamento() != null) referencia = parcela.getDataPagamento();
        if (!referencia.isAfter(parcela.getDataVencimento())) {
            return 0;
        }
        return ChronoUnit.DAYS.between(parcela.getDataVencimento(), referencia);
    }

    public BigDecimal calcularMulta(Parcela parcela, long diasAtraso) {
        if (diasAtraso <= 0) {
            return BigDecimal.ZERO;
        }
        return parcela.getValorOriginal().multiply(MULTA_FIXA).setScale(ESCALA, RoundingMode.HALF_UP);
    }

    public BigDecimal calcularJurosMora(Parcela parcela, long diasAtraso) {
        if (diasAtraso <= 0) {
            return BigDecimal.ZERO;
        }
        return parcela.getValorOriginal()
                .multiply(JUROS_MORA_DIARIO)
                .multiply(BigDecimal.valueOf(diasAtraso))
                .setScale(ESCALA, RoundingMode.HALF_UP);
    }

    /** Valor a ser cobrado hoje: original + multa + juros de mora, se em atraso. */
    public BigDecimal calcularValorAtualizado(Parcela parcela) {
        return CalculoFinanceiro.valorEmData(parcela, CalculoFinanceiro.hoje());
    }

    /**
     * Varre as parcelas pendentes vencidas e marca como ATRASADA.
     * Roda automaticamente todo dia a 01h e pode tambem ser chamada sob
     * demanda (ex.: antes de listar parcelas de um financiamento).
     */
    @Transactional
    @Scheduled(cron = "0 0 1 * * *")
    public void marcarParcelasAtrasadas() {
        // Atualiza somente o status ainda pendente. Nao salva copias de entidades
        // que poderiam sobrescrever um pagamento confirmado ao mesmo tempo.
        parcelaRepository.marcarAtrasadas(CalculoFinanceiro.hoje(), StatusParcela.PENDENTE, StatusParcela.ATRASADA);
    }
}
