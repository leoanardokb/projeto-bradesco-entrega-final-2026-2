package com.example.demo.controller;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import com.example.demo.auth.UsuarioResponse;
import com.example.demo.service.MinutaPdfService;
@RestController
public class MinutaPdfController {
    private final MinutaPdfService service;
    public MinutaPdfController(MinutaPdfService service){this.service=service;}
    @GetMapping(value="/api/financiamentos/{numero}/contrato/pdf",produces=MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> gerar(@PathVariable UUID numero,@RequestAttribute("usuarioAutenticado") UsuarioResponse u){
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"inline; filename=contrato-"+numero+".pdf")
            .contentType(MediaType.APPLICATION_PDF).body(service.gerar(numero,u.cpf()));
    }
}
