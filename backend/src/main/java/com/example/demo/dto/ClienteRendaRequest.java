package com.example.demo.dto;

import java.math.BigDecimal;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

/** A identidade do cliente vem da sessao, nunca do corpo da requisicao. */
public record ClienteRendaRequest(
        @NotNull(message = "Renda e obrigatoria")
        @DecimalMin(value = "0.01", message = "Renda deve ser maior que zero")
        @Digits(integer = 9, fraction = 2, message = "Renda deve ter ate 9 digitos inteiros e 2 decimais")
        BigDecimal renda
) {
}
