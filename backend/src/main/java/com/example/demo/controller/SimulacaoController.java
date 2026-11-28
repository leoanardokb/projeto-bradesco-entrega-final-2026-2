package com.example.demo.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.dto.SimulacaoRequest;
import com.example.demo.dto.SimulacaoResponse;
import com.example.demo.entity.Bem;
import com.example.demo.exception.EntityNotFoundException;
import com.example.demo.repository.BemRepository;
import com.example.demo.service.SimulacaoService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/simulacoes")
public class SimulacaoController {

    private final SimulacaoService simulacaoService;
    private final BemRepository bemRepository;

    public SimulacaoController(SimulacaoService simulacaoService, BemRepository bemRepository) {
        this.simulacaoService = simulacaoService;
        this.bemRepository = bemRepository;
    }

    /** Simula um financiamento com base no bem, entrada, prazo e taxa de juros (item 2.3). */
    @PostMapping
    public ResponseEntity<SimulacaoResponse> simular(@Valid @RequestBody SimulacaoRequest request,
            @org.springframework.web.bind.annotation.RequestAttribute("usuarioAutenticado") com.example.demo.auth.UsuarioResponse usuario) {
        Bem bem = bemRepository.findByIdAndProprietario_Id(request.bemId(), usuario.id())
                .orElseThrow(() -> new EntityNotFoundException("Bem nao encontrado."));

        SimulacaoResponse resposta = simulacaoService.simular(
                bem.getValor(), request.valorEntrada(), request.prazoMeses(), request.taxaJurosMensal(), request.sistemaAmortizacao());

        return ResponseEntity.ok(resposta);
    }
}
