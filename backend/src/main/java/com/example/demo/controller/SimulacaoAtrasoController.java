package com.example.demo.controller;

import com.example.demo.auth.UsuarioResponse;
import com.example.demo.dto.*;
import com.example.demo.service.SimulacaoAtrasoService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
public class SimulacaoAtrasoController {
    private final SimulacaoAtrasoService service;
    public SimulacaoAtrasoController(SimulacaoAtrasoService service) { this.service=service; }

    @PostMapping("/api/parcelas/{id}/simulacao-atraso")
    public SimulacaoAtrasoResponse simular(@PathVariable Long id, @Valid @RequestBody SimulacaoAtrasoRequest request,
            @RequestAttribute("usuarioAutenticado") UsuarioResponse usuario) {
        return service.simular(id,usuario.cpf(),request.diasAtraso().intValueExact());
    }
}
