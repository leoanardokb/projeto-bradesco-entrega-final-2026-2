package com.example.demo.controller;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.example.demo.auth.UsuarioResponse;
import com.example.demo.dto.ClienteRendaRequest;
import com.example.demo.dto.ClienteResponse;
import com.example.demo.dto.PerfilClienteResponse;
import com.example.demo.service.ClienteAtualService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/clientes")
public class ClienteController {
    private final ClienteAtualService clienteAtual;

    public ClienteController(ClienteAtualService clienteAtual) {
        this.clienteAtual = clienteAtual;
    }

    @GetMapping("/me")
    public PerfilClienteResponse consultar(@RequestAttribute("usuarioAutenticado") UsuarioResponse usuario) {
        return clienteAtual.consultar(usuario);
    }

    @PutMapping("/me")
    public PerfilClienteResponse salvarRenda(@RequestAttribute("usuarioAutenticado") UsuarioResponse usuario,
            @Valid @RequestBody ClienteRendaRequest request) {
        return clienteAtual.salvarRenda(usuario, request.renda());
    }

    @PutMapping("/me/perfil")
    public PerfilClienteResponse atualizarPerfil(@RequestAttribute("usuarioAutenticado") UsuarioResponse usuario,
            @Valid @RequestBody com.example.demo.dto.PerfilAtualizacaoRequest request) {
        return clienteAtual.atualizarPerfil(usuario, request);
    }

    @GetMapping
    public List<ClienteResponse> listar(@RequestAttribute("usuarioAutenticado") UsuarioResponse usuario) {
        return clienteAtual.listar(usuario);
    }

    @GetMapping("/{id}")
    public ClienteResponse buscarPorId(@RequestAttribute("usuarioAutenticado") UsuarioResponse usuario,
            @PathVariable Long id) {
        return clienteAtual.buscarPorId(usuario, id);
    }
}
