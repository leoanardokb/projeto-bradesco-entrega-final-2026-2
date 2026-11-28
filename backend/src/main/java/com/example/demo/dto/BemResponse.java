package com.example.demo.dto;
import java.math.BigDecimal;
import com.example.demo.entity.Bem;
import com.example.demo.enums.CategoriaBem;
public record BemResponse(Long id, String tipo, String descricao, BigDecimal valor, CategoriaBem categoria, DadosBem detalhes) {
    public static BemResponse de(Bem b) {
        return new BemResponse(b.getId(), b.getTipo(), b.getDescricao(), b.getValor(), b.getCategoria(), b.getDetalhes());
    }
}
