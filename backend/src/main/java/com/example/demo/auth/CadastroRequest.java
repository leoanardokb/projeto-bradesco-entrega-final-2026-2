package com.example.demo.auth;

import com.example.demo.validation.CpfValido;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record CadastroRequest(
    @NotBlank(message = "Informe o nome completo")
    @Size(min = 3, max = 120, message = "Nome deve ter de 3 a 120 caracteres")
    @Pattern(regexp = "^[\\p{L}][\\p{L}\\p{M} .'-]*$", message = "Nome deve conter apenas letras e separadores")
    String nome,

    @NotBlank(message = "Informe seu e-mail")
    @Email(message = "E-mail invalido")
    @Size(max = 254, message = "E-mail muito longo")
    String email,

    @NotBlank(message = "Informe o CPF") @CpfValido String cpf,

    @NotNull(message = "Informe a data de nascimento")
    @Past(message = "Nascimento deve estar no passado") LocalDate dataNascimento,

    @NotBlank(message = "Informe a senha")
    @Size(min = 10, max = 72, message = "Senha deve ter de 10 a 72 caracteres")
    String senha,

    @NotBlank(message = "Confirme a senha") String confirmarSenha,
    @Pattern(regexp = "^(?:[0-9 ()+.-]{10,20})?$", message = "Telefone invalido") String telefone
) {
    public CadastroRequest(String nome, String email, String cpf, LocalDate nascimento, String senha, String confirmarSenha) {
        this(nome, email, cpf, nascimento, senha, confirmarSenha, null);
    }
}
