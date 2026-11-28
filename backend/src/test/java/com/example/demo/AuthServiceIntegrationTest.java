package com.example.demo;

import com.example.demo.auth.AuthService;
import com.example.demo.auth.AutenticacaoException;
import com.example.demo.auth.CadastroRequest;
import com.example.demo.auth.LoginRequest;
import com.example.demo.exception.RegraNegocioException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

/** Persistencia de contas, credenciais reais, sessao e revogacao. */
@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:auth_integration;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
class AuthServiceIntegrationTest {
    @Autowired AuthService auth;

    @Test
    void cadastroLoginESaida() {
        String email = "usuario.teste@exemplo.com";
        var cadastro = new CadastroRequest("Maria Silva", email, "529.982.247-25",
                LocalDate.of(1996, 8, 12), "SenhaSegura2026", "SenhaSegura2026");
        var conta = auth.cadastrar(cadastro);
        assertEquals(email, conta.email());
        assertEquals("Maria Silva", conta.nome());
        assertThrows(RegraNegocioException.class, () -> auth.cadastrar(cadastro));
        assertThrows(AutenticacaoException.class,
                () -> auth.entrar(new LoginRequest(email, "senha-errada")));

        var sessao = auth.entrar(new LoginRequest(email, "SenhaSegura2026"));
        assertEquals(conta.id(), auth.identificar(sessao.token()).id());
        assertThrows(AutenticacaoException.class, () -> auth.identificar("token-inventado"));
        auth.sair(sessao.token());
        assertThrows(AutenticacaoException.class, () -> auth.identificar(sessao.token()));
    }
}
