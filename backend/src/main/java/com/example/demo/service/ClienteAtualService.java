package com.example.demo.service;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.demo.auth.UsuarioResponse;
import com.example.demo.dto.ClienteResponse;
import com.example.demo.dto.PerfilClienteResponse;
import com.example.demo.entity.Cliente;
import com.example.demo.exception.EntityNotFoundException;
import com.example.demo.repository.ClienteRepository;

/** Um unico titular por sessao, identificado pelo CPF da conta de acesso. */
@Service
public class ClienteAtualService {
    private final ClienteRepository clientes;
    private final com.example.demo.auth.UsuarioRepository usuarios;

    public ClienteAtualService(ClienteRepository clientes, com.example.demo.auth.UsuarioRepository usuarios) {
        this.clientes = clientes;
        this.usuarios = usuarios;
    }

    @Transactional
    public PerfilClienteResponse atualizarPerfil(UsuarioResponse conta, com.example.demo.dto.PerfilAtualizacaoRequest request) {
        var usuario = usuarios.findById(conta.id()).orElseThrow(() -> new EntityNotFoundException("Conta nao encontrada."));
        String email = request.email().trim().toLowerCase(java.util.Locale.ROOT);
        usuarios.findByEmail(email).filter(outro -> !outro.getId().equals(usuario.getId())).ifPresent(outro -> {
            throw new com.example.demo.exception.RegraNegocioException("Este e-mail ja esta cadastrado.");
        });
        usuario.setEmail(email);
        usuario.setTelefone(com.example.demo.auth.AuthService.normalizarTelefone(request.telefone()));
        usuarios.saveAndFlush(usuario);
        return salvarRenda(UsuarioResponse.de(usuario), request.renda());
    }

    @Transactional(readOnly = true)
    public PerfilClienteResponse consultar(UsuarioResponse usuario) {
        return PerfilClienteResponse.de(usuario, clientes.findByCpf(usuario.cpf()).orElse(null));
    }

    @Transactional
    public PerfilClienteResponse salvarRenda(UsuarioResponse usuario, BigDecimal renda) {
        Cliente cliente = clientes.findByCpf(usuario.cpf()).orElseGet(() -> {
            Cliente novo = new Cliente();
            novo.setCpf(usuario.cpf());
            novo.setScoreCredito(650);
            return novo;
        });
        cliente.setNome(usuario.nome());
        cliente.setDataNascimento(usuario.dataNascimento());
        cliente.setRenda(renda);
        return PerfilClienteResponse.de(usuario, clientes.save(cliente));
    }

    @Transactional(readOnly = true)
    public List<ClienteResponse> listar(UsuarioResponse usuario) {
        return clientes.findByCpf(usuario.cpf()).stream()
                .map(cliente -> dadosDaConta(usuario, cliente)).toList();
    }

    @Transactional(readOnly = true)
    public ClienteResponse buscarPorId(UsuarioResponse usuario, Long id) {
        Cliente cliente = clientes.findById(id)
                .filter(c -> usuario.cpf().equals(c.getCpf()))
                .orElseThrow(() -> new EntityNotFoundException("Cliente nao encontrado."));
        return dadosDaConta(usuario, cliente);
    }

    private ClienteResponse dadosDaConta(UsuarioResponse usuario, Cliente cliente) {
        return new ClienteResponse(cliente.getId(), usuario.cpf(), usuario.nome(),
                cliente.getRenda(), usuario.dataNascimento(), cliente.getScoreCredito());
    }
}
