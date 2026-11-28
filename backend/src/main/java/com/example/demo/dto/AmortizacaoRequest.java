package com.example.demo.dto;
import java.math.BigDecimal;
import java.time.LocalDate;
import jakarta.validation.constraints.*;
import com.example.demo.enums.ModalidadeAmortizacao;
public record AmortizacaoRequest(@NotNull @DecimalMin("0.01") @Digits(integer=9,fraction=2) BigDecimal valor,
    @NotNull ModalidadeAmortizacao modalidade, Long versaoEsperada, LocalDate dataReferencia) {}
