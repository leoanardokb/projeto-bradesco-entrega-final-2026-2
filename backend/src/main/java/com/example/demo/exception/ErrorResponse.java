package com.example.demo.exception;

import java.time.LocalDateTime;
import java.util.List;

/** Corpo padrao de erro devolvido pela API. */
public record ErrorResponse(
        LocalDateTime timestamp,
        int status,
        String error,
        List<String> messages
) {
    public static ErrorResponse of(int status, String error, String message) {
        return new ErrorResponse(LocalDateTime.now(), status, error, List.of(message));
    }

    public static ErrorResponse of(int status, String error, List<String> messages) {
        return new ErrorResponse(LocalDateTime.now(), status, error, messages);
    }
}
