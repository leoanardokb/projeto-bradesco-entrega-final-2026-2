package com.example.demo.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/** Confere o formato e os dois digitos verificadores do CPF. */
public class CpfValidator implements ConstraintValidator<CpfValido, String> {
    @Override
    public boolean isValid(String valor, ConstraintValidatorContext context) {
        return cpfValido(valor);
    }

    public static boolean cpfValido(String valor) {
        if (valor == null || !valor.matches("(?:[0-9]{11}|[0-9]{3}\\.[0-9]{3}\\.[0-9]{3}-[0-9]{2})")) {
            return false;
        }
        String cpf = valor.replaceAll("[^0-9]", "");
        if (cpf.chars().allMatch(c -> c == cpf.charAt(0))) {
            return false;
        }
        for (int tamanho = 9; tamanho <= 10; tamanho++) {
            int soma = 0;
            for (int i = 0; i < tamanho; i++) {
                soma += (cpf.charAt(i) - '0') * (tamanho + 1 - i);
            }
            int resto = (soma * 10) % 11;
            int digito = resto == 10 ? 0 : resto;
            if (digito != cpf.charAt(tamanho) - '0') {
                return false;
            }
        }
        return true;
    }
}
