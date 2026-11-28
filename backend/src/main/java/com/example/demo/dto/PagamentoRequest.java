package com.example.demo.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;

public record PagamentoRequest(
        @NotNull(message = "Valor pago e obrigatorio") @DecimalMin(value = "0.01", message = "Valor pago deve ser maior que zero") @Digits(integer = 9, fraction = 2, message = "Pagamento deve ter ate 2 casas decimais") BigDecimal valorPago
) {
}
