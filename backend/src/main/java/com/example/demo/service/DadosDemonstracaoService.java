package com.example.demo.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import com.example.demo.auth.*;
import com.example.demo.dto.*;
import com.example.demo.entity.*;
import com.example.demo.enums.*;
import com.example.demo.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Um unico exemplo privado. A migracao dos exemplos antigos acontece somente uma vez. */
@Service
public class DadosDemonstracaoService {
    public static final String EMAIL = "demonstracao@projeto.local";
    public static final String SENHA = "DemoBradesco2026";
    public static final String CPF = "00000000191";
    public static final int VERSAO = 2;
    private static final String DESCRICAO = "Honda Fit - exemplo com parcela em atraso";
    private static final Map<String,String> EXEMPLOS_ANTIGOS = Map.of(
        "Toyota Corolla - exemplo aprovado e com parcela paga", "Corolla",
        DESCRICAO, "Fit",
        "Apartamento - exemplo de financiamento quitado", "Apartamento");
    private final UsuarioRepository usuarios;
    private final AuthService auth;
    private final ClienteAtualService clientes;
    private final BemRepository bens;
    private final FinanciamentoService financiamentos;
    private final FinanciamentoRepository registros;
    private final AmortizacaoService amortizacoes;
    private final AmortizacaoRepository historico;

    public DadosDemonstracaoService(UsuarioRepository usuarios, AuthService auth, ClienteAtualService clientes,
            BemRepository bens, FinanciamentoService financiamentos, FinanciamentoRepository registros,
            AmortizacaoService amortizacoes, AmortizacaoRepository historico) {
        this.usuarios=usuarios;this.auth=auth;this.clientes=clientes;this.bens=bens;
        this.financiamentos=financiamentos;this.registros=registros;this.amortizacoes=amortizacoes;this.historico=historico;
    }

    @Transactional
    public void carregar() {
        Usuario usuario=usuarios.findByCpf(CPF).filter(Usuario::isDemonstracao).orElse(null);
        if (usuario!=null) {
            if (usuario.getVersaoDemonstracao()>=VERSAO) return;
            removerExemplosAntigos(usuario);
        } else {
            // Nunca reaproveita uma conta pessoal que use os identificadores de demonstracao.
            if (usuarios.existsByEmail(EMAIL) || usuarios.existsByCpf(CPF)) return;
            UsuarioResponse conta=auth.cadastrar(new CadastroRequest("Cliente Demonstracao", EMAIL, CPF,
                LocalDate.of(1990,1,15),SENHA,SENHA));
            usuario=usuarios.findById(conta.id()).orElseThrow();
            usuario.setDemonstracao(true);
        }
        UsuarioResponse conta=UsuarioResponse.de(usuario);
        var perfil=clientes.salvarRenda(conta,new BigDecimal("50000.00"));
        criar(usuario,conta,perfil.id());
        usuario.setVersaoDemonstracao(VERSAO);
        usuarios.saveAndFlush(usuario);
    }

    private void removerExemplosAntigos(Usuario usuario) {
        var antigos=bens.findByProprietario_IdOrderByIdAsc(usuario.getId()).stream()
            .filter(b -> b.getDescricao()!=null && b.getTipo().equals(EXEMPLOS_ANTIGOS.get(b.getDescricao()))).toList();
        for (Bem bem:antigos) {
            // Protege qualquer vinculo inesperado de outro titular, inclusive em um banco modificado manualmente.
            if (registros.cpfsQueUtilizaramBem(bem.getId()).stream().anyMatch(cpf -> !usuario.getCpf().equals(cpf))) continue;
            var contratos=registros.findByCliente_Cpf(usuario.getCpf()).stream()
                .filter(f -> f.getBem().getId().equals(bem.getId())).toList();
            for (Financiamento f:contratos) {
                historico.deleteAll(historico.findByFinanciamento_NumeroSolicitacaoOrderByIdDesc(f.getNumeroSolicitacao()));
                historico.flush();
                registros.delete(f);
            }
            registros.flush();
            bens.delete(bem);
            bens.flush();
        }
    }

    private void criar(Usuario usuario,UsuarioResponse conta,Long clienteId) {
        Bem bem=new Bem();bem.setProprietario(usuario);bem.setTipo("Fit");bem.setDescricao(DESCRICAO);
        bem.setCategoria(CategoriaBem.VEICULO);bem.setValor(new BigDecimal("35000.00"));bens.save(bem);
        Financiamento f=financiamentos.solicitar(new FinanciamentoRequest(clienteId,bem.getId(),new BigDecimal("10000.00"),
            12,new BigDecimal("1.50"),SistemaAmortizacao.PRICE),conta);
        f.setExemploDemonstracao(true);
        LocalDate primeiroVencimento=CalculoFinanceiro.hoje().minusDays(10);
        LocalDate inicio=primeiroVencimento.minusMonths(1);
        f.setDataSolicitacao(inicio);f.setDataAnalise(inicio);f.getContrato().setDataEmissao(inicio);
        for (Parcela p:f.getParcelas()) {
            p.setDataVencimento(primeiroVencimento.plusMonths(p.getNumero()-1));
            p.setStatus(p.getDataVencimento().isBefore(CalculoFinanceiro.hoje())?StatusParcela.ATRASADA:StatusParcela.PENDENTE);
        }
        f.setSaldoDevedor(CalculoFinanceiro.saldoEmData(f,CalculoFinanceiro.hoje()));
        amortizacoes.atualizarTotal(f);
        registros.saveAndFlush(f);
    }
}
