package com.example.demo.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.example.demo.entity.Cliente;

public record ClienteResponse(
        Long id,
        String cpf,
        String nome,
        BigDecimal renda,
        LocalDate dataNascimento,
        Integer scoreCredito
) {
    public static ClienteResponse de(Cliente cliente) {
        return new ClienteResponse(
                cliente.getId(),
                cliente.getCpf(),
                cliente.getNome(),
                cliente.getRenda(),
                cliente.getDataNascimento(),
                cliente.getScoreCredito()
        );
    }
}
