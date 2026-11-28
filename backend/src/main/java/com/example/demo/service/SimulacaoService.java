package com.example.demo.service;
import java.math.*;
import com.example.demo.dto.*;
import com.example.demo.enums.SistemaAmortizacao;
import com.example.demo.exception.RegraNegocioException;
import org.springframework.stereotype.Service;
@Service
public class SimulacaoService {
    public SimulacaoResponse simular(BigDecimal bem, BigDecimal entrada, int prazo, BigDecimal juros) {
        return simular(bem,entrada,prazo,juros,SistemaAmortizacao.PRICE);
    }
    public SimulacaoResponse simular(BigDecimal bem, BigDecimal entrada, int prazo, BigDecimal juros, SistemaAmortizacao sistema) {
        if (entrada.signum()<0 || entrada.compareTo(bem)>=0) throw new RegraNegocioException("A entrada deve ser menor que o valor do bem e nao negativa.");
        BigDecimal principal=CalculoFinanceiro.moeda(bem.subtract(entrada));
        sistema=sistema==null?SistemaAmortizacao.PRICE:sistema;
        var plano=CalculoFinanceiro.cronograma(principal,prazo,juros,sistema);
        BigDecimal total=plano.stream().map(CronogramaParcela::prestacao).reduce(BigDecimal.ZERO,BigDecimal::add);
        return new SimulacaoResponse(bem,entrada,principal,juros,plano.size(),plano.get(0).prestacao(),
            CalculoFinanceiro.moeda(total.subtract(principal)),total,sistema,plano.get(plano.size()-1).prestacao(),
            CalculoFinanceiro.moeda(total.add(entrada)),principal.multiply(new BigDecimal("100")).divide(bem,2,RoundingMode.HALF_UP),
            CalculoFinanceiro.anual(juros),plano);
    }
    public BigDecimal calcularValorParcela(BigDecimal principal,int prazo,BigDecimal juros) {
        return CalculoFinanceiro.prestacaoPrice(principal,prazo,juros,1);
    }
}
