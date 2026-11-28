package com.example.demo.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.dto.BemRequest;
import com.example.demo.dto.BemResponse;
import com.example.demo.entity.Bem;
import com.example.demo.exception.EntityNotFoundException;
import com.example.demo.exception.RegraNegocioException;
import com.example.demo.repository.BemRepository;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/bens")
public class BemController {

    private final BemRepository bemRepository;
    private final com.example.demo.auth.UsuarioRepository usuarios;

    public BemController(BemRepository bemRepository, com.example.demo.auth.UsuarioRepository usuarios) {
        this.bemRepository = bemRepository;
        this.usuarios = usuarios;
    }

    @PostMapping
    public ResponseEntity<BemResponse> cadastrar(@Valid @RequestBody BemRequest request,
            @org.springframework.web.bind.annotation.RequestAttribute("usuarioAutenticado") com.example.demo.auth.UsuarioResponse usuario) {
        String tipoNormalizado = request.tipo().trim();
        if (tipoNormalizado.length() < 2) {
            throw new RegraNegocioException("Informe um tipo de bem com pelo menos 2 caracteres.");
        }
        Bem bem = new Bem();
        bem.setProprietario(usuarios.getReferenceById(usuario.id()));
        bem.setTipo(tipoNormalizado);
        bem.setDescricao(request.descricao() == null ? null : request.descricao().trim());
        bem.setValor(request.valor());
        bem.setCategoria(request.categoria());
        validarDetalhes(request.detalhes());
        bem.setDetalhes(request.detalhes());

        bem = bemRepository.save(bem);
        return ResponseEntity.status(HttpStatus.CREATED).body(BemResponse.de(bem));
    }

    @org.springframework.web.bind.annotation.PutMapping("/{id}")
    public BemResponse editar(@PathVariable Long id, @Valid @RequestBody BemRequest request,
            @org.springframework.web.bind.annotation.RequestAttribute("usuarioAutenticado") com.example.demo.auth.UsuarioResponse usuario) {
        Bem bem = bemRepository.findByIdAndProprietario_Id(id, usuario.id()).orElseThrow(() -> new EntityNotFoundException("Bem nao encontrado."));
        String tipo = request.tipo().trim();
        if (tipo.length() < 2) throw new RegraNegocioException("Informe um tipo de bem com pelo menos 2 caracteres.");
        validarDetalhes(request.detalhes());
        bem.setTipo(tipo); bem.setDescricao(request.descricao() == null ? null : request.descricao().trim());
        bem.setValor(request.valor()); bem.setCategoria(request.categoria()); bem.setDetalhes(request.detalhes());
        return BemResponse.de(bemRepository.save(bem));
    }

    private void validarDetalhes(com.example.demo.dto.DadosBem d) {
        if (d == null) return;
        if (d.ano() != null && d.ano() > java.time.LocalDate.now().getYear() + 1)
            throw new RegraNegocioException("Ano do veiculo deve ser ate o proximo ano.");
        if (d.condicao() != null && !java.util.Set.of("NOVO", "SEMINOVO", "USADO").contains(d.condicao()))
            throw new RegraNegocioException("Condicao do bem invalida.");
    }

    @GetMapping
    public List<BemResponse> listarTodos(@org.springframework.web.bind.annotation.RequestAttribute("usuarioAutenticado") com.example.demo.auth.UsuarioResponse usuario) {
        return bemRepository.findByProprietario_IdOrderByIdAsc(usuario.id()).stream().map(BemResponse::de).toList();
    }

    @GetMapping("/{id}")
    public BemResponse buscarPorId(@PathVariable Long id,
            @org.springframework.web.bind.annotation.RequestAttribute("usuarioAutenticado") com.example.demo.auth.UsuarioResponse usuario) {
        Bem bem = bemRepository.findByIdAndProprietario_Id(id, usuario.id())
                .orElseThrow(() -> new EntityNotFoundException("Bem nao encontrado: " + id));
        return BemResponse.de(bem);
    }
}
