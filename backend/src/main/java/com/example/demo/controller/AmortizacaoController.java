package com.example.demo.controller;
import java.util.*;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import com.example.demo.auth.UsuarioResponse;
import com.example.demo.dto.*;
import com.example.demo.service.AmortizacaoService;
@RestController @RequestMapping("/api/financiamentos/{numero}/amortizacoes")
public class AmortizacaoController {
    private final AmortizacaoService service;
    public AmortizacaoController(AmortizacaoService service) { this.service=service; }
    @PostMapping("/simular")
    public AmortizacaoResponse simular(@PathVariable UUID numero,@RequestAttribute("usuarioAutenticado") UsuarioResponse u,@Valid @RequestBody AmortizacaoRequest r) {
        return service.simular(numero,u.cpf(),r);
    }
    @PostMapping
    public AmortizacaoResponse confirmar(@PathVariable UUID numero,@RequestAttribute("usuarioAutenticado") UsuarioResponse u,@Valid @RequestBody AmortizacaoRequest r) {
        return service.confirmar(numero,u.cpf(),r);
    }
    @GetMapping
    public List<AmortizacaoHistorico> listar(@PathVariable UUID numero,@RequestAttribute("usuarioAutenticado") UsuarioResponse u) { return service.listar(numero,u.cpf()); }
}
