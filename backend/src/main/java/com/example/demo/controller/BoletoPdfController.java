package com.example.demo.controller;

import com.example.demo.auth.UsuarioResponse;
import com.example.demo.service.BoletoPdfService;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BoletoPdfController {
    private final BoletoPdfService service;

    public BoletoPdfController(BoletoPdfService service) {
        this.service = service;
    }

    @GetMapping(value = "/api/parcelas/{id}/boleto/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> gerar(@PathVariable Long id,
            @RequestAttribute("usuarioAutenticado") UsuarioResponse usuario) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=boleto-demonstrativo-parcela-" + id + ".pdf")
                .contentType(MediaType.APPLICATION_PDF).body(service.gerar(id, usuario.cpf()));
    }
}
