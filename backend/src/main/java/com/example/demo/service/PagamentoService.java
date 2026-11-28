package com.example.demo.service;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.demo.entity.*;
import com.example.demo.enums.*;
import com.example.demo.exception.*;
import com.example.demo.repository.*;
@Service
public class PagamentoService {
    private final ParcelaRepository parcelas;
    private final FinanciamentoRepository financiamentos;
    private final AmortizacaoService amortizacoes;
    public PagamentoService(ParcelaRepository p,FinanciamentoRepository f,AmortizacaoService a) { parcelas=p;financiamentos=f;amortizacoes=a; }
    @Transactional
    public Parcela registrarPagamento(Long id,BigDecimal valor) {
        var numero=parcelas.numeroDoFinanciamento(id).orElseThrow(() -> new EntityNotFoundException("Parcela nao encontrada."));
        Financiamento f=financiamentos.bloquear(numero).orElseThrow(() -> new EntityNotFoundException("Financiamento nao encontrado."));
        Parcela p=parcelas.findById(id).orElseThrow(() -> new EntityNotFoundException("Parcela nao encontrada."));
        if (!p.isAtiva()) throw new RegraNegocioException("Parcela substituida por um novo cronograma. Atualize a pagina.");
        if (p.getStatus()==StatusParcela.PAGA) throw new RegraNegocioException("Parcela ja se encontra paga.");
        if (f.getStatus()!=StatusFinanciamento.APROVADO) throw new RegraNegocioException("Financiamento indisponivel para pagamento.");
        BigDecimal exigido=CalculoFinanceiro.valorEmData(p,CalculoFinanceiro.hoje());
        if (valor==null || valor.compareTo(exigido)!=0) throw new RegraNegocioException("Pagamento deve corresponder ao valor atualizado da parcela ("+exigido+"). Atualize a pagina.");
        p.setValorPago(exigido);p.setDescontoAntecipacao(p.getValorOriginal().subtract(exigido).max(BigDecimal.ZERO));
        p.setDataPagamento(CalculoFinanceiro.hoje());p.setStatus(StatusParcela.PAGA);
        parcelas.save(p);
        f.setSaldoDevedor(CalculoFinanceiro.saldoEmData(f,CalculoFinanceiro.hoje()));
        var pendentes=CalculoFinanceiro.pendentes(f);
        f.setValorParcela(pendentes.isEmpty()?CalculoFinanceiro.ZERO:pendentes.get(0).getValorOriginal());
        if (pendentes.isEmpty()) f.setStatus(StatusFinanciamento.QUITADO);
        amortizacoes.atualizarTotal(f);financiamentos.saveAndFlush(f);
        return p;
    }
}
