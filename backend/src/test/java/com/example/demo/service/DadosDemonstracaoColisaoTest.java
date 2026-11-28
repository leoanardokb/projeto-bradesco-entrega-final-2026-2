package com.example.demo.service;

import com.example.demo.auth.AuthService;
import com.example.demo.auth.Usuario;
import com.example.demo.auth.UsuarioRepository;
import com.example.demo.repository.BemRepository;
import com.example.demo.repository.AmortizacaoRepository;
import com.example.demo.repository.FinanciamentoRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DadosDemonstracaoColisaoTest {
    @Test
    void emailPreexistenteNaoTemSenhaDadosOuProprietarioReaproveitados() {
        var usuarios = mock(UsuarioRepository.class);
        var auth = mock(AuthService.class);
        var clientes = mock(ClienteAtualService.class);
        var bens = mock(BemRepository.class);
        var financiamentos = mock(FinanciamentoService.class);
        var registros = mock(FinanciamentoRepository.class);
        var amortizacoes = mock(AmortizacaoService.class);
        var historico = mock(AmortizacaoRepository.class);
        when(usuarios.existsByEmail(DadosDemonstracaoService.EMAIL)).thenReturn(true);

        var servico = new DadosDemonstracaoService(usuarios, auth, clientes, bens, financiamentos, registros, amortizacoes, historico);
        assertDoesNotThrow(servico::carregar);

        verify(usuarios, never()).save(any(Usuario.class));
        verify(usuarios, never()).saveAndFlush(any(Usuario.class));
        verifyNoInteractions(auth, clientes, bens, financiamentos, registros, amortizacoes, historico);
    }

    @Test
    void cpfPreexistenteComOutroEmailTambemImpedeCriarOuModificarExemplos() {
        var usuarios = mock(UsuarioRepository.class);
        var auth = mock(AuthService.class);
        var clientes = mock(ClienteAtualService.class);
        var bens = mock(BemRepository.class);
        var financiamentos = mock(FinanciamentoService.class);
        var registros = mock(FinanciamentoRepository.class);
        var amortizacoes = mock(AmortizacaoService.class);
        var historico = mock(AmortizacaoRepository.class);
        when(usuarios.existsByEmail(DadosDemonstracaoService.EMAIL)).thenReturn(false);
        when(usuarios.existsByCpf(DadosDemonstracaoService.CPF)).thenReturn(true);
        var contaPessoal = new Usuario();
        contaPessoal.setCpf(DadosDemonstracaoService.CPF);
        contaPessoal.setEmail("conta.pessoal@example.com");
        contaPessoal.setSenhaHash("hash-original");
        when(usuarios.findByCpf(DadosDemonstracaoService.CPF)).thenReturn(Optional.of(contaPessoal));

        var servico = new DadosDemonstracaoService(usuarios, auth, clientes, bens, financiamentos, registros, amortizacoes, historico);
        assertDoesNotThrow(servico::carregar);

        verify(usuarios, never()).save(any(Usuario.class));
        verify(usuarios, never()).saveAndFlush(any(Usuario.class));
        verifyNoInteractions(auth, clientes, bens, financiamentos, registros, amortizacoes, historico);
        assertFalse(contaPessoal.isDemonstracao());
        assertEquals("conta.pessoal@example.com", contaPessoal.getEmail());
        assertEquals("hash-original", contaPessoal.getSenhaHash());
    }
}
