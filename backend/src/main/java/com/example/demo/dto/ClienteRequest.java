package com.example.demo.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.example.demo.validation.CpfValido;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ClienteRequest(
        @NotBlank(message = "CPF e obrigatorio") @CpfValido String cpf,
        @NotBlank(message = "Nome e obrigatorio")
        @Size(min = 3, max = 120, message = "Nome deve ter de 3 a 120 caracteres")
        @Pattern(regexp = "^[\\p{L}][\\p{L}\\p{M} .'-]*$", message = "Nome deve conter apenas letras e separadores validos") String nome,
        @NotNull(message = "Renda e obrigatoria")
        @DecimalMin(value = "0.01", message = "Renda deve ser maior que zero")
        @Digits(integer = 9, fraction = 2, message = "Renda deve ter ate 9 digitos inteiros e 2 decimais") BigDecimal renda,
        @NotNull(message = "Data de nascimento e obrigatoria")
        @Past(message = "Data de nascimento deve estar no passado") LocalDate dataNascimento,
        @Min(value = 0, message = "Score deve estar entre 0 e 1000")
        @Max(value = 1000, message = "Score deve estar entre 0 e 1000") Integer scoreCredito
) {
}
