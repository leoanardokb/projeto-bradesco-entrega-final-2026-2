package com.example.demo.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.dto.ContratoResponse;
import com.example.demo.dto.FinanciamentoRequest;
import com.example.demo.dto.FinanciamentoResponse;
import com.example.demo.entity.Financiamento;
import com.example.demo.exception.EntityNotFoundException;
import com.example.demo.service.FinanciamentoService;
import com.example.demo.service.ClienteAtualService;
import com.example.demo.auth.UsuarioResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/financiamentos")
public class FinanciamentoController {

    private final FinanciamentoService financiamentoService;
    private final ClienteAtualService clienteAtual;

    public FinanciamentoController(FinanciamentoService financiamentoService, ClienteAtualService clienteAtual) {
        this.financiamentoService = financiamentoService;
        this.clienteAtual = clienteAtual;
    }

    /**
     * Converte uma simulacao em proposta de financiamento (2.4), gera o
     * numero de solicitacao e dispara a analise automatica (2.5). Se
     * aprovado, contrato (2.6) e parcelas (2.7) ja saem gerados.
     */
    @PostMapping
    public ResponseEntity<FinanciamentoResponse> solicitar(@Valid @RequestBody FinanciamentoRequest request,
            @RequestAttribute("usuarioAutenticado") UsuarioResponse usuario) {
        clienteAtual.buscarPorId(usuario, request.clienteId());
        Financiamento financiamento = financiamentoService.solicitar(request, usuario);
        return ResponseEntity.status(HttpStatus.CREATED).body(FinanciamentoResponse.de(financiamento));
    }

    @GetMapping
    public List<FinanciamentoResponse> listarTodos(@RequestAttribute("usuarioAutenticado") UsuarioResponse usuario) {
        return financiamentoService.listarDoCliente(usuario.cpf()).stream().map(FinanciamentoResponse::de).toList();
    }

    @GetMapping("/{numeroSolicitacao}")
    public FinanciamentoResponse buscarPorNumero(@PathVariable UUID numeroSolicitacao,
            @RequestAttribute("usuarioAutenticado") UsuarioResponse usuario) {
        return FinanciamentoResponse.de(financiamentoService.buscarDoCliente(numeroSolicitacao, usuario.cpf()));
    }

    /** Contrato gerado apos aprovacao (2.6). */
    @GetMapping("/{numeroSolicitacao}/contrato")
    public ContratoResponse buscarContrato(@PathVariable UUID numeroSolicitacao,
            @RequestAttribute("usuarioAutenticado") UsuarioResponse usuario) {
        Financiamento financiamento = financiamentoService.buscarDoCliente(numeroSolicitacao, usuario.cpf());
        if (financiamento.getContrato() == null) {
            throw new EntityNotFoundException(
                    "Financiamento " + numeroSolicitacao + " ainda nao possui contrato (status: " + financiamento.getStatus() + ").");
        }
        return ContratoResponse.de(financiamento.getContrato());
    }
}
