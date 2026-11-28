package com.example.demo.exception;

/** Lancada quando uma entidade solicitada nao e encontrada. */
public class EntityNotFoundException extends RuntimeException {
    public EntityNotFoundException(String message) {
        super(message);
    }
}
