package com.example.demo.service;

import java.math.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import com.example.demo.dto.CronogramaParcela;
import com.example.demo.entity.*;
import com.example.demo.enums.*;
import com.example.demo.exception.RegraNegocioException;

/** Capitalizacao mensal. Valores monetarios em centavos, juros calculados sobre saldo remanescente.
 * Price: PV = PMT * soma dos fatores de desconto (metodologia da Calculadora do Cidadao/BCB).
 * Antecipacao: valor presente dos fluxos vincendos, descontados pela taxa contratada (CMN 5.004).
 */
public final class CalculoFinanceiro {
    private CalculoFinanceiro() {}
    public static LocalDate hoje() { return LocalDate.now(java.time.ZoneId.of("America/Sao_Paulo")); }
    public static final MathContext MC = MathContext.DECIMAL128;
    public static final BigDecimal ZERO = new BigDecimal("0.00");
    public static BigDecimal moeda(BigDecimal v) { return v.setScale(2, RoundingMode.HALF_UP); }
    public static BigDecimal taxa(BigDecimal percentual) { return percentual.divide(new BigDecimal("100"), MC); }
    public static BigDecimal fator(BigDecimal percentual, double meses) {
        if (percentual.signum() == 0 || meses == 0) return BigDecimal.ONE;
        BigDecimal base = BigDecimal.ONE.add(taxa(percentual));
        int inteiros = (int)Math.floor(meses);
        BigDecimal inteiro = base.pow(inteiros, MC);
        double fracao = meses - inteiros;
        return fracao < 1e-12 ? inteiro : inteiro.multiply(BigDecimal.valueOf(Math.pow(base.doubleValue(), fracao)), MC);
    }
    public static BigDecimal anual(BigDecimal mensal) {
        return fator(mensal, 12).subtract(BigDecimal.ONE).multiply(new BigDecimal("100")).setScale(4, RoundingMode.HALF_UP);
    }
    public static double mesesAte(LocalDate referencia, LocalDate vencimento) {
        if (!vencimento.isAfter(referencia)) return 0;
        long meses = ChronoUnit.MONTHS.between(referencia, vencimento);
        if (referencia.plusMonths(meses + 1).equals(vencimento)) return meses + 1;
        LocalDate ancora = vencimento.minusMonths(meses);
        long dias = ChronoUnit.DAYS.between(referencia, ancora);
        long periodo = ChronoUnit.DAYS.between(ancora.minusMonths(1), ancora);
        return meses + (double)dias / periodo;
    }
    public static BigDecimal prestacaoPrice(BigDecimal principal, int prazo, BigDecimal juros, double primeiroPeriodo) {
        BigDecimal descontos = BigDecimal.ZERO;
        for (int n=0;n<prazo;n++) descontos = descontos.add(BigDecimal.ONE.divide(fator(juros, primeiroPeriodo+n), MC));
        return moeda(principal.divide(descontos, MC));
    }
    public static List<CronogramaParcela> cronograma(BigDecimal principal, int prazo, BigDecimal juros, SistemaAmortizacao sistema) {
        return cronograma(principal, prazo, juros, sistema, null, null, 1);
    }
    public static List<CronogramaParcela> cronograma(BigDecimal principal, int prazo, BigDecimal juros,
            SistemaAmortizacao sistema, BigDecimal parcelaMantida, BigDecimal amortizacaoMantida, double primeiroPeriodo) {
        if (prazo < 1 || prazo > 420 || principal.signum() <= 0 || juros.signum() < 0)
            throw new RegraNegocioException("Parametros do financiamento invalidos.");
        if (principal.compareTo(new BigDecimal("0.01").multiply(BigDecimal.valueOf(prazo))) < 0)
            throw new RegraNegocioException("Reduza o prazo: a amortizacao media deve ser de pelo menos R$ 0,01.");
        List<CronogramaParcela> plano = new ArrayList<>();
        BigDecimal saldo = moeda(principal);
        BigDecimal pmt = parcelaMantida != null ? parcelaMantida : prestacaoPrice(saldo, prazo, juros, primeiroPeriodo);
        BigDecimal quota = amortizacaoMantida != null ? amortizacaoMantida : moeda(saldo.divide(BigDecimal.valueOf(prazo), MC));
        for (int n=1;n<=prazo && saldo.signum()>0;n++) {
            BigDecimal inicial = saldo;
            BigDecimal encargo = moeda(saldo.multiply(fator(juros,n==1?primeiroPeriodo:1).subtract(BigDecimal.ONE), MC));
            BigDecimal amort = sistema == SistemaAmortizacao.SAC ? quota : pmt.subtract(encargo);
            // Parcelas anteriores podem ter sido antecipadas: o intervalo ate a primeira remanescente
            // pode exceder um mes. Nesse caso a primeira linha evidencia os juros acumulados.
            if (amort.signum() < 0 && (n != 1 || primeiroPeriodo <= 1))
                throw new RegraNegocioException("Parcela insuficiente para os juros do periodo.");
            if (n==prazo || amort.compareTo(saldo)>0) amort=saldo;
            saldo=moeda(saldo.subtract(amort));
            plano.add(new CronogramaParcela(n,inicial,moeda(amort.add(encargo)),encargo,moeda(amort),saldo));
        }
        return List.copyOf(plano);
    }
    public static List<Parcela> pendentes(Financiamento f) {
        return f.getParcelas().stream().filter(Parcela::isAtiva).filter(p -> p.getStatus()!=StatusParcela.PAGA)
            .sorted(Comparator.comparing(Parcela::getDataVencimento).thenComparing(Parcela::getNumero)).toList();
    }
    public static BigDecimal valorEmData(Parcela p, LocalDate data) {
        if (p.getStatus()==StatusParcela.PAGA) return p.getValorPago()!=null?p.getValorPago():p.getValorOriginal();
        long dias = Math.max(0,ChronoUnit.DAYS.between(p.getDataVencimento(),data));
        if (dias>0) return moeda(p.getValorOriginal().add(moeda(p.getValorOriginal().multiply(new BigDecimal("0.02"))))
            .add(moeda(p.getValorOriginal().multiply(new BigDecimal("0.00033")).multiply(BigDecimal.valueOf(dias)))));
        return moeda(p.getValorOriginal().divide(fator(p.getFinanciamento().getTaxaJurosMensal(),mesesAte(data,p.getDataVencimento())),MC));
    }
    public static BigDecimal saldoEmData(Financiamento f, LocalDate data) {
        BigDecimal saldo=BigDecimal.ZERO;
        for (Parcela p:pendentes(f)) {
            if (p.getDataVencimento().isBefore(data)) saldo=saldo.add(valorEmData(p,data));
            else saldo=saldo.add(p.getValorOriginal().divide(fator(f.getTaxaJurosMensal(),mesesAte(data,p.getDataVencimento())),MC));
        }
        return moeda(saldo);
    }
}
