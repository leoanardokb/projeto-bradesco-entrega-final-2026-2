package com.example.demo.validation;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.example.demo.dto.BemRequest;
import com.example.demo.dto.ClienteRequest;
import com.example.demo.dto.FinanciamentoRequest;
import com.example.demo.dto.PagamentoRequest;
import com.example.demo.dto.SimulacaoRequest;
import com.example.demo.enums.CategoriaBem;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RequestValidationTest {
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void rejeitaClienteComCamposIncoerentes() {
        var request = new ClienteRequest("11111111111", "123", new BigDecimal("-10"),
                LocalDate.now().plusDays(1), 1001);
        assertTrue(validator.validate(request).size() >= 4);
    }

    @Test
    void aceitaClienteComDadosValidos() {
        var request = new ClienteRequest("529.982.247-25", "Maria Silva", new BigDecimal("4500.50"),
                LocalDate.of(1990, 10, 9), 650);
        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void rejeitaBemPrazoJurosEPagamentoIncoerentes() {
        var bem = new BemRequest("!", "Teste", BigDecimal.ZERO, CategoriaBem.VEICULO);
        var simulacao = new SimulacaoRequest(-1L, new BigDecimal("100.001"), 421, new BigDecimal("20.01"));
        var financiamento = new FinanciamentoRequest(-1L, -2L, BigDecimal.ZERO, 0, BigDecimal.ZERO);
        var pagamento = new PagamentoRequest(new BigDecimal("-0.01"));
        assertFalse(validator.validate(bem).isEmpty());
        assertFalse(validator.validate(simulacao).isEmpty());
        assertFalse(validator.validate(financiamento).isEmpty());
        assertFalse(validator.validate(pagamento).isEmpty());
    }
}
