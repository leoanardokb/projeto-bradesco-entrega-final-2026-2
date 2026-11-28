package com.example.demo;

import com.example.demo.auth.LoginResponse;
import com.example.demo.auth.UsuarioRepository;
import com.example.demo.dto.BemResponse;
import com.example.demo.dto.FinanciamentoResponse;
import com.example.demo.dto.ParcelaResponse;
import com.example.demo.enums.StatusFinanciamento;
import com.example.demo.enums.StatusParcela;
import com.example.demo.service.CalculoFinanceiro;
import com.example.demo.service.DadosDemonstracaoService;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import tools.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "app.demo.enabled=true",
        "spring.datasource.url=jdbc:h2:mem:demo-financeiro;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class DemoFinanceiroIntegrationTest {
    private static final String EMAIL = "demonstracao@projeto.local";
    private static final String SENHA = "DemoBradesco2026";
    private final HttpClient http = HttpClient.newHttpClient();

    @Autowired ObjectMapper mapper;
    @Autowired Environment ambiente;
    @Autowired DadosDemonstracaoService demonstracao;
    @Autowired UsuarioRepository usuarios;

    private HttpResponse<byte[]> request(String metodo, String caminho, String token, Object corpo) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://localhost:" + ambiente.getProperty("local.server.port") + caminho))
                .header("Content-Type", "application/json");
        if (token != null) builder.header("Authorization", "Bearer " + token);
        builder.method(metodo, corpo == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(corpo)));
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofByteArray());
    }

    private <T> T ler(HttpResponse<byte[]> resposta, Class<T> tipo) throws Exception {
        assertTrue(resposta.statusCode() >= 200 && resposta.statusCode() < 300,
                () -> resposta.statusCode() + ": " + new String(resposta.body(), StandardCharsets.UTF_8));
        return mapper.readValue(resposta.body(), tipo);
    }

    private FinanciamentoResponse[] financiamentos(String token) throws Exception {
        return ler(request("GET", "/api/financiamentos", token, null), FinanciamentoResponse[].class);
    }

    private ParcelaResponse[] parcelas(String token, FinanciamentoResponse financiamento) throws Exception {
        return ler(request("GET", "/api/financiamentos/" + financiamento.numeroSolicitacao() + "/parcelas",
                token, null), ParcelaResponse[].class);
    }

    private Set<Long> idsDosBens(BemResponse[] bens) {
        return Arrays.stream(bens).map(BemResponse::id).collect(Collectors.toSet());
    }

    @Test
    void unicoExemploAtrasadoEPrivadoEReinicioNaoDesfazPagamentoNemDuplicaDados() throws Exception {
        LoginResponse login = ler(request("POST", "/api/auth/login", null,
                Map.of("email", EMAIL, "senha", SENHA)), LoginResponse.class);
        String token = login.token();
        assertEquals("00000000191", login.usuario().cpf());
        var contaDemo = usuarios.findByEmail(EMAIL).orElseThrow();
        assertTrue(contaDemo.isDemonstracao());
        assertEquals(2, contaDemo.getVersaoDemonstracao());
        assertNotEquals(SENHA, contaDemo.getSenhaHash());

        BemResponse[] bens = ler(request("GET", "/api/bens", token, null), BemResponse[].class);
        FinanciamentoResponse[] exemplos = financiamentos(token);
        assertEquals(1, bens.length);
        assertEquals(1, exemplos.length);
        assertEquals(1, idsDosBens(bens).size());
        assertEquals(idsDosBens(bens), Arrays.stream(exemplos).map(FinanciamentoResponse::bemId).collect(Collectors.toSet()));

        assertEquals("Fit", bens[0].tipo());
        FinanciamentoResponse atrasado = exemplos[0];
        assertEquals(StatusFinanciamento.APROVADO, atrasado.status());
        assertEquals(1, atrasado.parcelasAtrasadas());
        assertEquals(0, atrasado.parcelasPagas());
        assertEquals(12, atrasado.parcelasPendentes());
        assertTrue(atrasado.saldoDevedor().signum() > 0);
        ParcelaResponse[] parcelasAtrasadas = parcelas(token, atrasado);
        assertEquals(12, parcelasAtrasadas.length);
        ParcelaResponse vencida = Arrays.stream(parcelasAtrasadas).filter(p -> p.status() == StatusParcela.ATRASADA).findFirst().orElseThrow();
        assertEquals(CalculoFinanceiro.hoje().minusDays(10), vencida.dataVencimento());
        assertEquals(10L, vencida.diasAtraso());
        assertTrue(vencida.valorAtualizado().compareTo(vencida.valorOriginal()) > 0);
        assertEquals(11, Arrays.stream(parcelasAtrasadas)
                .filter(p -> p.status() == StatusParcela.PENDENTE && p.dataVencimento().isAfter(CalculoFinanceiro.hoje())).count());
        ParcelaResponse pagamento = ler(request("POST", "/api/parcelas/" + vencida.id() + "/pagamentos", token,
                Map.of("valorPago", vencida.valorAtualizado())), ParcelaResponse.class);
        assertEquals(StatusParcela.PAGA, pagamento.status());
        FinanciamentoResponse depoisDoPagamento = ler(request("GET", "/api/financiamentos/" + atrasado.numeroSolicitacao(), token, null),
                FinanciamentoResponse.class);
        assertEquals(1, depoisDoPagamento.parcelasPagas());
        assertEquals(0, depoisDoPagamento.parcelasAtrasadas());
        assertTrue(depoisDoPagamento.saldoDevedor().compareTo(atrasado.saldoDevedor()) < 0);
        ParcelaResponse pagaAntesDoReinicio = ler(request("GET", "/api/parcelas/" + vencida.id(), token, null), ParcelaResponse.class);

        demonstracao.carregar();
        demonstracao.carregar();
        assertEquals(1, financiamentos(token).length);
        assertEquals(idsDosBens(bens), idsDosBens(ler(request("GET", "/api/bens", token, null), BemResponse[].class)));
        assertEquals(depoisDoPagamento, ler(request("GET", "/api/financiamentos/" + atrasado.numeroSolicitacao(), token, null), FinanciamentoResponse.class));
        assertEquals(pagaAntesDoReinicio, ler(request("GET", "/api/parcelas/" + vencida.id(), token, null), ParcelaResponse.class));

        var cadastro = Map.of("nome", "Outro Cliente", "cpf", "52998224725", "dataNascimento", "1994-08-12",
                "email", "outra.conta@example.com", "senha", "OutraSenha2026", "confirmarSenha", "OutraSenha2026");
        assertEquals(201, request("POST", "/api/auth/register", null, cadastro).statusCode());
        LoginResponse outraConta = ler(request("POST", "/api/auth/login", null,
                Map.of("email", "outra.conta@example.com", "senha", "OutraSenha2026")), LoginResponse.class);
        assertFalse(usuarios.findById(outraConta.usuario().id()).orElseThrow().isDemonstracao());
        assertEquals(0, ler(request("GET", "/api/bens", outraConta.token(), null), BemResponse[].class).length);
        assertEquals(0, financiamentos(outraConta.token()).length);
        assertEquals(404, request("GET", "/api/bens/" + bens[0].id(), outraConta.token(), null).statusCode());
        assertEquals(404, request("GET", "/api/financiamentos/" + atrasado.numeroSolicitacao(), outraConta.token(), null).statusCode());
        assertEquals(404, request("GET", "/api/parcelas/" + vencida.id(), outraConta.token(), null).statusCode());
        assertEquals(401, request("GET", "/api/financiamentos", null, null).statusCode());
        assertEquals(1, financiamentos(token).length);
    }
}
