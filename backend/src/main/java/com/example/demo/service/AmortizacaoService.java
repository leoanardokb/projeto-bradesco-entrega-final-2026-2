package com.example.demo.service;

import java.math.*;
import java.time.LocalDate;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.demo.dto.*;
import com.example.demo.entity.*;
import com.example.demo.enums.*;
import com.example.demo.exception.*;
import com.example.demo.repository.*;

@Service
public class AmortizacaoService {
    private final FinanciamentoRepository financiamentos;
    private final AmortizacaoRepository historico;
    public AmortizacaoService(FinanciamentoRepository f, AmortizacaoRepository h) { financiamentos=f;historico=h; }

    private Financiamento titular(UUID numero,String cpf,boolean bloquear) {
        Financiamento f=(bloquear?financiamentos.bloquear(numero):financiamentos.findByNumeroSolicitacaoAndCliente_Cpf(numero,cpf))
            .filter(v -> cpf.equals(v.getCliente().getCpf())).orElseThrow(() -> new EntityNotFoundException("Financiamento nao encontrado."));
        if (f.getStatus()!=StatusFinanciamento.APROVADO) throw new RegraNegocioException("Amortizacao disponivel somente para financiamento aprovado e em aberto.");
        return f;
    }
    @Transactional(readOnly=true)
    public AmortizacaoResponse simular(UUID numero,String cpf,AmortizacaoRequest r) { return calcular(titular(numero,cpf,false),r); }

    private AmortizacaoResponse calcular(Financiamento f,AmortizacaoRequest r) {
        LocalDate hoje=CalculoFinanceiro.hoje();
        var pendentes=CalculoFinanceiro.pendentes(f);
        if (pendentes.isEmpty()) throw new RegraNegocioException("Nao ha parcelas em aberto.");
        if (pendentes.stream().anyMatch(p -> !p.getDataVencimento().isAfter(hoje)))
            throw new RegraNegocioException("Pague as parcelas vencidas ou com vencimento hoje antes de antecipar o saldo futuro.");
        BigDecimal antes=CalculoFinanceiro.saldoEmData(f,hoje);
        BigDecimal valor=CalculoFinanceiro.moeda(r.valor());
        if (valor.compareTo(antes)>0) throw new RegraNegocioException("A amortizacao deve ser de ate "+antes+" (saldo para quitacao hoje).");
        BigDecimal depois=antes.subtract(valor);
        BigDecimal somaAntes=pendentes.stream().map(Parcela::getValorOriginal).reduce(BigDecimal.ZERO,BigDecimal::add);
        List<CronogramaParcela> plano=List.of();
        if (depois.signum()>0) {
            boolean reduzirPrazo=r.modalidade()==ModalidadeAmortizacao.REDUZIR_PRAZO;
            BigDecimal manterParcela=reduzirPrazo?pendentes.get(0).getValorOriginal():null;
            BigDecimal manterAmortizacao=reduzirPrazo ? (pendentes.get(0).getAmortizacao()!=null?pendentes.get(0).getAmortizacao():
                CalculoFinanceiro.moeda(f.getValorFinanciado().divide(BigDecimal.valueOf(f.getContrato().getPrazoMeses()),CalculoFinanceiro.MC))) : null;
            plano=CalculoFinanceiro.cronograma(depois,pendentes.size(),f.getTaxaJurosMensal(),f.getSistemaAmortizacao(),
                manterParcela,manterAmortizacao,CalculoFinanceiro.mesesAte(hoje,pendentes.get(0).getDataVencimento()));
        }
        BigDecimal somaDepois=plano.stream().map(CronogramaParcela::prestacao).reduce(BigDecimal.ZERO,BigDecimal::add);
        BigDecimal jurosAntes=CalculoFinanceiro.moeda(somaAntes.subtract(antes));
        BigDecimal jurosDepois=CalculoFinanceiro.moeda(somaDepois.subtract(depois));
        return new AmortizacaoResponse(hoje,f.getVersao(),r.modalidade(),valor,antes,depois,pendentes.size(),plano.size(),
            pendentes.get(0).getValorOriginal(),plano.isEmpty()?CalculoFinanceiro.ZERO:plano.get(0).prestacao(),
            jurosAntes,jurosDepois,CalculoFinanceiro.moeda(jurosAntes.subtract(jurosDepois)),f.getTaxaJurosMensal(),plano);
    }
    @Transactional
    public AmortizacaoResponse confirmar(UUID numero,String cpf,AmortizacaoRequest r) {
        Financiamento f=titular(numero,cpf,true);
        if (r.versaoEsperada()==null || r.versaoEsperada()!=f.getVersao() || !CalculoFinanceiro.hoje().equals(r.dataReferencia()))
            throw new RegraNegocioException("A cotacao mudou ou expirou. Simule novamente antes de confirmar.");
        AmortizacaoResponse resultado=calcular(f,r);
        var anteriores=CalculoFinanceiro.pendentes(f);
        int proximo=anteriores.get(0).getNumero();
        LocalDate primeiroVencimento=anteriores.get(0).getDataVencimento();
        // Mantem as parcelas substituidas para auditoria; pagamentos anteriores nunca sao reescritos.
        anteriores.forEach(p -> p.setAtiva(false));
        for (int i=0;i<resultado.cronograma().size();i++) {
            var linha=resultado.cronograma().get(i);
            Parcela p=new Parcela();p.setFinanciamento(f);p.setNumero(proximo+i);
            p.setValorOriginal(linha.prestacao());p.setSaldoInicial(linha.saldoInicial());p.setJuros(linha.juros());
            p.setAmortizacao(linha.amortizacao());p.setSaldoFinal(linha.saldoFinal());p.setStatus(StatusParcela.PENDENTE);
            p.setDataVencimento(i<anteriores.size()?anteriores.get(i).getDataVencimento():primeiroVencimento.plusMonths(i));
            f.getParcelas().add(p);
        }
        Amortizacao a=new Amortizacao();a.setFinanciamento(f);a.setData(resultado.dataReferencia());a.setValor(resultado.valor());
        a.setModalidade(resultado.modalidade());a.setSaldoAntes(resultado.saldoAntes());a.setSaldoDepois(resultado.saldoDepois());
        a.setEconomiaJuros(resultado.economiaJuros());a.setParcelasAntes(resultado.parcelasAntes());a.setParcelasDepois(resultado.parcelasDepois());
        historico.save(a);
        f.setPrazoMeses((int)f.getParcelas().stream().filter(Parcela::isAtiva).count());
        f.setValorParcela(resultado.parcelaDepois());f.setSaldoDevedor(resultado.saldoDepois());
        if (resultado.saldoDepois().signum()==0) f.setStatus(StatusFinanciamento.QUITADO);
        atualizarTotal(f);
        financiamentos.saveAndFlush(f);
        return resultado;
    }
    public void atualizarTotal(Financiamento f) {
        BigDecimal parcelas=f.getParcelas().stream().filter(Parcela::isAtiva)
            .map(p -> p.getStatus()==StatusParcela.PAGA && p.getValorPago()!=null?p.getValorPago():p.getValorOriginal())
            .reduce(BigDecimal.ZERO,BigDecimal::add);
        BigDecimal extras=historico.findByFinanciamento_NumeroSolicitacaoOrderByIdDesc(f.getNumeroSolicitacao()).stream()
            .map(Amortizacao::getValor).reduce(BigDecimal.ZERO,BigDecimal::add);
        f.setValorTotalPago(CalculoFinanceiro.moeda(parcelas.add(extras)));
    }
    @Transactional(readOnly=true)
    public List<AmortizacaoHistorico> listar(UUID numero,String cpf) {
        financiamentos.findByNumeroSolicitacaoAndCliente_Cpf(numero,cpf).orElseThrow(() -> new EntityNotFoundException("Financiamento nao encontrado."));
        return historico.findByFinanciamento_NumeroSolicitacaoOrderByIdDesc(numero).stream().map(AmortizacaoHistorico::de).toList();
    }
}
