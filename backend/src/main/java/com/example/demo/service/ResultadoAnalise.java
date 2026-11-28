package com.example.demo.service;

import java.util.List;

/** Resultado da analise automatica de uma proposta de financiamento. */
public record ResultadoAnalise(boolean aprovado, List<String> motivos) {

    public static ResultadoAnalise criarAprovado() {
        return new ResultadoAnalise(true, List.of());
    }

    public static ResultadoAnalise reprovado(List<String> motivos) {
        return new ResultadoAnalise(false, motivos);
    }
}
