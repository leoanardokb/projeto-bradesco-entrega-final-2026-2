package com.example.demo.validation;

import com.example.demo.auth.CadastroRequest;
import java.time.LocalDate;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CadastroContaValidationTest {
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void rejeitaCpfNomeEmailSenhaEDataInvalidos() {
        var registro = new CadastroRequest("123", "email-invalido", "111.111.111-11",
                LocalDate.now().plusDays(1), "curta", "curta");
        assertTrue(validator.validate(registro).size() >= 5);
    }

    @Test
    void aceitaFormatosValidos() {
        var registro = new CadastroRequest("Maria Silva", "maria@exemplo.com", "529.982.247-25",
                LocalDate.of(1995, 5, 20), "SenhaSuper2026", "SenhaSuper2026");
        assertTrue(validator.validate(registro).isEmpty());
    }
}
