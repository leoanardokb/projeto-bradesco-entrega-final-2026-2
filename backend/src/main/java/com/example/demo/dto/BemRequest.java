package com.example.demo.dto;

import java.math.BigDecimal;
import com.example.demo.enums.CategoriaBem;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record BemRequest(
        @NotBlank(message = "Tipo e obrigatorio")
        @Size(min = 2, max = 60, message = "Tipo deve ter de 2 a 60 caracteres")
        @Pattern(regexp = "^[\\p{L}0-9][\\p{L}\\p{M}0-9 /.'-]*$", message = "Tipo contem caracteres invalidos") String tipo,
        @Size(max = 255, message = "Descricao deve ter no maximo 255 caracteres") String descricao,
        @NotNull(message = "Valor e obrigatorio")
        @DecimalMin(value = "0.01", message = "O valor do bem deve ser maior que zero")
        @Digits(integer = 9, fraction = 2, message = "Valor deve ter ate 9 digitos inteiros e 2 decimais") BigDecimal valor,
        @NotNull(message = "Categoria e obrigatoria") CategoriaBem categoria,
        @jakarta.validation.Valid DadosBem detalhes
) {
    public BemRequest(String tipo, String descricao, BigDecimal valor, CategoriaBem categoria) {
        this(tipo, descricao, valor, categoria, null);
    }
}
