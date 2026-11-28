package com.example.demo.dto;
import jakarta.validation.constraints.*;
public record DadosBem(
    @Size(max=30) String tipoVeiculo, @Size(max=60) String marca, @Size(max=100) String modelo,
    @Min(1900) @Max(2100) Integer ano, @Size(max=40) String cor,
    @Size(max=30) String identificacao, @Size(max=20) String condicao,
    @Size(max=40) String tipoImovel, @Size(max=2) String estado, @Size(max=100) String cidade,
    @Size(max=100) String bairro, @Pattern(regexp="^(?:[0-9]{8}|[0-9]{5}-[0-9]{3})?$") String cep,
    @Size(max=150) String logradouro, @Size(max=20) String numero
) {}
