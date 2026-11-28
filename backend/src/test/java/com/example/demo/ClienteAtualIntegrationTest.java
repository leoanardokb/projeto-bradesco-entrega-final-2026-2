package com.example.demo;

import com.example.demo.auth.AuthService;
import com.example.demo.auth.CadastroRequest;
import com.example.demo.auth.LoginRequest;
import com.example.demo.auth.LoginResponse;
import com.example.demo.dto.ClienteResponse;
import com.example.demo.dto.FinanciamentoResponse;
import com.example.demo.dto.ParcelaResponse;
import com.example.demo.dto.PerfilClienteResponse;
import com.example.demo.entity.Cliente;
import com.example.demo.repository.ClienteRepository;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.*;

/** Verifica o perfil e o isolamento do titular atraves da API HTTP real. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.datasource.url=jdbc:h2:mem:cliente_atual;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
class ClienteAtualIntegrationTest {
    @Autowired AuthService auth;
    @Autowired ClienteRepository clientes;
    @Autowired ObjectMapper mapper;
    @Autowired Environment environment;
    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void perfilVemDaContaESomenteRendaPodeSerAlterada() throws Exception {
        var sessao = conta("Maria Silva", "52998224725", "maria@exemplo.com");
        var perfil = ler(enviar("GET", "/api/clientes/me", sessao.token(), null), PerfilClienteResponse.class);
        assertEquals("Maria Silva", perfil.nome());
        assertEquals("52998224725", perfil.cpf());
        assertEquals("maria@exemplo.com", perfil.email());
        assertEquals(LocalDate.of(1996, 8, 12), perfil.dataNascimento());
        assertNull(perfil.id());
        assertNull(perfil.renda());
        assertEquals(401, enviar("GET", "/api/clientes/me", null, null).statusCode());

        var resposta = enviar("PUT", "/api/clientes/me", sessao.token(), Map.of(
                "renda", 5000, "nome", "Outra Pessoa", "cpf", "11144477735",
                "scoreCredito", 1000, "dataNascimento", "2000-01-01"));
        var salvo = ler(resposta, PerfilClienteResponse.class);
        assertEquals(perfil.nome(), salvo.nome());
        assertEquals(perfil.cpf(), salvo.cpf());
        assertEquals(perfil.dataNascimento(), salvo.dataNascimento());
        assertEquals(0, new BigDecimal("5000").compareTo(salvo.renda()));
        assertEquals(650, salvo.scoreCredito());

        var atualizado = ler(enviar("PUT", "/api/clientes/me", sessao.token(), Map.of("renda", 6000)), PerfilClienteResponse.class);
        assertEquals(salvo.id(), atualizado.id());
        assertEquals(1, clientes.findAll().stream().filter(c -> c.getCpf().equals(perfil.cpf())).count());
        for (Object valor : new Object[]{0, -1, 1.001, 1_000_000_000L}) {
            assertEquals(400, enviar("PUT", "/api/clientes/me", sessao.token(), Map.of("renda", valor)).statusCode());
        }
        assertEquals(400, enviar("PUT", "/api/clientes/me", sessao.token(), Map.of()).statusCode());
        long antes = clientes.count();
        assertEquals(405, enviar("POST", "/api/clientes", sessao.token(), Map.of("nome", "Outra Pessoa")).statusCode());
        assertEquals(antes, clientes.count());
    }

    @Test
    void clienteExistenteComMesmoCpfMantemIdRendaEScore() throws Exception {
        Cliente existente = new Cliente();
        existente.setCpf("12345678909");
        existente.setNome("Nome Anterior");
        existente.setDataNascimento(LocalDate.of(1990, 1, 1));
        existente.setRenda(new BigDecimal("4200.50"));
        existente.setScoreCredito(720);
        existente = clientes.save(existente);
        var sessao = conta("Carlos Souza", "12345678909", "carlos@exemplo.com");
        var perfil = ler(enviar("GET", "/api/clientes/me", sessao.token(), null), PerfilClienteResponse.class);
        assertEquals(existente.getId(), perfil.id());
        assertEquals("Carlos Souza", perfil.nome());
        assertEquals(0, existente.getRenda().compareTo(perfil.renda()));
        assertEquals(720, perfil.scoreCredito());
        var salvo = ler(enviar("PUT", "/api/clientes/me", sessao.token(), Map.of("renda", 4500)), PerfilClienteResponse.class);
        assertEquals(existente.getId(), salvo.id());
        assertEquals(720, salvo.scoreCredito());
    }

    @Test
    void duasContasNaoConsultamNemUsamDadosUmaDaOutra() throws Exception {
        var titular = conta("Ana Costa", "11144477735", "ana@exemplo.com");
        var outra = conta("Pedro Lima", "16899535009", "pedro@exemplo.com");
        var clienteA = ler(enviar("PUT", "/api/clientes/me", titular.token(), Map.of("renda", 10000)), PerfilClienteResponse.class);
        var clienteB = ler(enviar("PUT", "/api/clientes/me", outra.token(), Map.of("renda", 8000)), PerfilClienteResponse.class);
        var lista = ler(enviar("GET", "/api/clientes", titular.token(), null), ClienteResponse[].class);
        assertEquals(1, lista.length);
        assertEquals(clienteA.id(), lista[0].id());
        assertEquals(404, enviar("GET", "/api/clientes/" + clienteB.id(), titular.token(), null).statusCode());

        var bem = enviar("POST", "/api/bens", titular.token(), Map.of(
                "tipo", "Sedan", "descricao", "Veiculo de teste", "valor", 20000, "categoria", "VEICULO"));
        assertEquals(201, bem.statusCode());
        Number bemId = (Number) mapper.readValue(bem.body(), Map.class).get("id");
        var pedido = Map.of("clienteId", clienteA.id(), "bemId", bemId,
                "valorEntrada", 5000, "prazoMeses", 24, "taxaJurosMensal", 1.5);
        var proposta = ler(enviar("POST", "/api/financiamentos", titular.token(), pedido), FinanciamentoResponse.class);
        assertEquals(clienteA.id(), proposta.clienteId());
        assertEquals(404, enviar("POST", "/api/financiamentos", outra.token(), pedido).statusCode());
        var listaOutra = ler(enviar("GET", "/api/financiamentos", outra.token(), null), FinanciamentoResponse[].class);
        assertEquals(0, listaOutra.length);
        String caminho = "/api/financiamentos/" + proposta.numeroSolicitacao();
        assertEquals(404, enviar("GET", caminho, outra.token(), null).statusCode());
        assertEquals(404, enviar("GET", caminho + "/contrato", outra.token(), null).statusCode());
        assertEquals(404, enviar("GET", caminho + "/parcelas", outra.token(), null).statusCode());
        assertEquals(200, enviar("GET", caminho, titular.token(), null).statusCode());
        assertEquals(200, enviar("GET", caminho + "/contrato", titular.token(), null).statusCode());
        var parcelas = ler(enviar("GET", caminho + "/parcelas", titular.token(), null), ParcelaResponse[].class);
        assertEquals(24, parcelas.length);
        String parcela = "/api/parcelas/" + parcelas[0].id();
        assertEquals(404, enviar("GET", parcela, outra.token(), null).statusCode());
        assertEquals(404, enviar("POST", parcela + "/pagamentos", outra.token(), Map.of("valorPago", parcelas[0].valorAtualizado())).statusCode());
        assertEquals(200, enviar("POST", parcela + "/pagamentos", titular.token(), Map.of("valorPago", parcelas[0].valorAtualizado())).statusCode());
    }

    private LoginResponse conta(String nome, String cpf, String email) {
        auth.cadastrar(new CadastroRequest(nome, email, cpf, LocalDate.of(1996, 8, 12), "SenhaSegura2026", "SenhaSegura2026"));
        return auth.entrar(new LoginRequest(email, "SenhaSegura2026"));
    }

    private HttpResponse<String> enviar(String metodo, String caminho, String token, Object corpo) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + environment.getProperty("local.server.port") + caminho))
                .header("Content-Type", "application/json");
        if (token != null) request.header("Authorization", "Bearer " + token);
        request.method(metodo, corpo == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(corpo)));
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private <T> T ler(HttpResponse<String> response, Class<T> tipo) throws Exception {
        assertTrue(response.statusCode() >= 200 && response.statusCode() < 300, response.body());
        return mapper.readValue(response.body(), tipo);
    }
}
