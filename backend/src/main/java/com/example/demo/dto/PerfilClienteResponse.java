package com.example.demo.dto;
import java.math.BigDecimal;
import java.time.LocalDate;
import com.example.demo.auth.UsuarioResponse;
import com.example.demo.entity.Cliente;
public record PerfilClienteResponse(Long id, String nome, String cpf, String email, LocalDate dataNascimento,
        BigDecimal renda, Integer scoreCredito, String telefone) {
    public static PerfilClienteResponse de(UsuarioResponse u, Cliente c) {
        return new PerfilClienteResponse(c == null ? null : c.getId(), u.nome(), u.cpf(), u.email(), u.dataNascimento(),
            c == null ? null : c.getRenda(), c == null ? null : c.getScoreCredito(), u.telefone());
    }
}
