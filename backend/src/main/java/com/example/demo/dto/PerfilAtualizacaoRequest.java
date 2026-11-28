package com.example.demo.dto;
import java.math.BigDecimal;
import jakarta.validation.constraints.*;
public record PerfilAtualizacaoRequest(
    @NotBlank @Email @Size(max=254) String email,
    @NotNull @DecimalMin("0.01") @Digits(integer=9, fraction=2) BigDecimal renda,
    @Pattern(regexp="^(?:[0-9 ()+.-]{10,20})?$", message="Telefone invalido") String telefone
) {}
