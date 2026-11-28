package com.example.demo.validation;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CpfValidatorTest {
    @Test
    void aceitaCpfCorretoComESemMascara() {
        assertTrue(CpfValidator.cpfValido("52998224725"));
        assertTrue(CpfValidator.cpfValido("529.982.247-25"));
    }

    @Test
    void rejeitaCpfInvalidoOuRepetido() {
        assertFalse(CpfValidator.cpfValido("52998224726"));
        assertFalse(CpfValidator.cpfValido("11111111111"));
        assertFalse(CpfValidator.cpfValido("123"));
        assertFalse(CpfValidator.cpfValido(null));
    }
}
