package com.example.demo.auth;
import java.time.LocalDate;
public record UsuarioResponse(Long id, String nome, String email, LocalDate dataNascimento, String cpf, String telefone) {
    public UsuarioResponse(Long id, String nome, String email, LocalDate nascimento, String cpf) {
        this(id, nome, email, nascimento, cpf, null);
    }
    public static UsuarioResponse de(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getNome(), u.getEmail(), u.getDataNascimento(), u.getCpf(), u.getTelefone());
    }
}
