package com.example.demo.exception;

/** Lancada quando uma regra de negocio e violada (ex.: valor invalido, parcela ja paga). */
public class RegraNegocioException extends RuntimeException {
    public RegraNegocioException(String message) {
        super(message);
    }
}
