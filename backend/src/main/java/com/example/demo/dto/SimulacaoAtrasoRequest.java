package com.example.demo.dto;

import java.math.BigDecimal;
import jakarta.validation.constraints.*;

public record SimulacaoAtrasoRequest(@NotNull @DecimalMin("0") @DecimalMax("3650")
        @Digits(integer=4,fraction=0) BigDecimal diasAtraso) {}
