package com.example.demo.service;

import java.time.LocalDate;
import java.util.*;
import com.example.demo.auth.Usuario;
import com.example.demo.entity.*;
import com.example.demo.enums.*;
import com.example.demo.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Somente o financiamento automatico da conta demo volta ao estado inicial no novo login. */
@Service
public class DemoSessaoService {
    private final FinanciamentoRepository financiamentos;
    private final AmortizacaoRepository amortizacoes;

    public DemoSessaoService(FinanciamentoRepository financiamentos, AmortizacaoRepository amortizacoes) {
        this.financiamentos=financiamentos;this.amortizacoes=amortizacoes;
    }

    public boolean contaDemonstrativa(Usuario usuario) {
        return usuario.isDemonstracao() && DadosDemonstracaoService.CPF.equals(usuario.getCpf());
    }

    @Transactional
    public void restaurar(Usuario usuario) {
        if (!contaDemonstrativa(usuario)) return;
        var ids=financiamentos.exemplosDoCliente(usuario.getCpf());
        if (ids.isEmpty()) ids=identificarExemploLegado(usuario);
        for (UUID numero:ids) {
            // Incrementa a versao para invalidar previas feitas na sessao anterior.
            Financiamento f=financiamentos.bloquearParaRestaurarExemplo(numero).orElseThrow();
            if (!usuario.getCpf().equals(f.getCliente().getCpf()) || f.getContrato()==null ||
                    f.getBem().getProprietario()==null || !usuario.getId().equals(f.getBem().getProprietario().getId())) continue;
            Contrato original=f.getContrato();
            amortizacoes.deleteAll(amortizacoes.findByFinanciamento_NumeroSolicitacaoOrderByIdDesc(numero));
            amortizacoes.flush();
            f.getParcelas().clear();
            financiamentos.flush();
            f.setExemploDemonstracao(true);
            f.setValorFinanciado(original.getValorFinanciado());
            f.setTaxaJurosMensal(original.getTaxaJurosMensal());
            f.setPrazoMeses(original.getPrazoMeses());
            var plano=CalculoFinanceiro.cronograma(f.getValorFinanciado(),f.getPrazoMeses(),
                f.getTaxaJurosMensal(),f.getSistemaAmortizacao());
            LocalDate vencimento=CalculoFinanceiro.hoje().minusDays(10);
            for (var linha:plano) {
                Parcela p=new Parcela();p.setFinanciamento(f);p.setNumero(linha.numero());
                p.setValorOriginal(linha.prestacao());p.setSaldoInicial(linha.saldoInicial());p.setJuros(linha.juros());
                p.setAmortizacao(linha.amortizacao());p.setSaldoFinal(linha.saldoFinal());
                p.setDataVencimento(vencimento.plusMonths(linha.numero()-1));
                p.setStatus(p.getDataVencimento().isBefore(CalculoFinanceiro.hoje())?StatusParcela.ATRASADA:StatusParcela.PENDENTE);
                f.getParcelas().add(p);
            }
            f.setStatus(StatusFinanciamento.APROVADO);f.setMotivoReprovacao(null);
            f.setValorParcela(plano.get(0).prestacao());f.setValorTotalPago(original.getValorTotalPago());
            f.setSaldoDevedor(CalculoFinanceiro.saldoEmData(f,CalculoFinanceiro.hoje()));
            financiamentos.saveAndFlush(f);
        }
    }

    /** A versao anterior ainda nao tinha marcador; identifica apenas o template original conhecido. */
    private List<UUID> identificarExemploLegado(Usuario usuario) {
        // A projecao nao carrega entidades/parcelas antes de adquirir o bloqueio.
        // Assim, um pagamento ainda em andamento da sessao antiga nao deixa uma versao velha no contexto.
        var candidatos=financiamentos.candidatosLegadosDemonstracao(usuario.getCpf(),usuario.getId());
        if (candidatos.isEmpty()) return List.of();
        LocalDate primeiraEmissao=candidatos.get(0).getEmissao();
        // Nao escolhe arbitrariamente entre registros historicos indistinguiveis.
        if (candidatos.stream().filter(f -> primeiraEmissao.equals(f.getEmissao())).count()!=1) return List.of();
        return List.of(candidatos.get(0).getNumero());
    }
}
