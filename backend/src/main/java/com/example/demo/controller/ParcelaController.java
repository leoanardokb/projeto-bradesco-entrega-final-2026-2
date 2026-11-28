package com.example.demo.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.dto.ParcelaResponse;
import com.example.demo.dto.PagamentoRequest;
import com.example.demo.entity.Parcela;
import com.example.demo.exception.EntityNotFoundException;
import com.example.demo.repository.ParcelaRepository;
import com.example.demo.service.InadimplenciaService;
import com.example.demo.service.PagamentoService;
import com.example.demo.service.FinanciamentoService;
import com.example.demo.auth.UsuarioResponse;

import jakarta.validation.Valid;

/**
 * Controle de parcelas (2.7), registro de pagamentos (2.8) e visualizacao
 * dos efeitos da inadimplencia sobre cada parcela (2.9).
 */
@RestController
public class ParcelaController {

    private final ParcelaRepository parcelaRepository;
    private final InadimplenciaService inadimplenciaService;
    private final PagamentoService pagamentoService;
    private final FinanciamentoService financiamentoService;

    public ParcelaController(ParcelaRepository parcelaRepository,
                              InadimplenciaService inadimplenciaService,
                              PagamentoService pagamentoService,
                              FinanciamentoService financiamentoService) {
        this.parcelaRepository = parcelaRepository;
        this.inadimplenciaService = inadimplenciaService;
        this.pagamentoService = pagamentoService;
        this.financiamentoService = financiamentoService;
    }

    @GetMapping("/api/financiamentos/{numeroSolicitacao}/parcelas")
    public List<ParcelaResponse> listarPorFinanciamento(@PathVariable UUID numeroSolicitacao,
            @RequestAttribute("usuarioAutenticado") UsuarioResponse usuario) {
        financiamentoService.buscarDoCliente(numeroSolicitacao, usuario.cpf());
        inadimplenciaService.marcarParcelasAtrasadas();

        return parcelaRepository.findByFinanciamento_NumeroSolicitacaoOrderByNumeroAsc(numeroSolicitacao)
                .stream().filter(Parcela::isAtiva)
                .map(this::toResponse)
                .toList();
    }

    @GetMapping("/api/parcelas/{id}")
    public ParcelaResponse buscarPorId(@PathVariable Long id,
            @RequestAttribute("usuarioAutenticado") UsuarioResponse usuario) {
        verificarTitular(id, usuario);
        inadimplenciaService.marcarParcelasAtrasadas();

        Parcela parcela = parcelaRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Parcela nao encontrada: " + id));
        if (!parcela.isAtiva()) throw new EntityNotFoundException("Parcela substituida por um novo cronograma.");
        return toResponse(parcela);
    }

    /** Registra o pagamento de uma parcela (2.8), aplicando multa e juros de mora se em atraso (2.9). */
    @PostMapping("/api/parcelas/{id}/pagamentos")
    public ResponseEntity<ParcelaResponse> pagar(@PathVariable Long id, @Valid @RequestBody PagamentoRequest request,
            @RequestAttribute("usuarioAutenticado") UsuarioResponse usuario) {
        verificarTitular(id, usuario);
        Parcela parcela = pagamentoService.registrarPagamento(id, request.valorPago());
        return ResponseEntity.ok(toResponse(parcela));
    }

    private ParcelaResponse toResponse(Parcela parcela) {
        long diasAtraso = inadimplenciaService.diasAtraso(parcela, com.example.demo.service.CalculoFinanceiro.hoje());
        var multa = inadimplenciaService.calcularMulta(parcela, diasAtraso);
        var juros = inadimplenciaService.calcularJurosMora(parcela, diasAtraso);
        var valorAtualizado = inadimplenciaService.calcularValorAtualizado(parcela);
        return ParcelaResponse.de(parcela, valorAtualizado, diasAtraso, multa, juros);
    }

    private void verificarTitular(Long id, UsuarioResponse usuario) {
        if (!parcelaRepository.existsByIdAndFinanciamento_Cliente_Cpf(id, usuario.cpf())) {
            throw new EntityNotFoundException("Parcela nao encontrada.");
        }
    }
}
