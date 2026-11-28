package com.example.demo;

import com.example.demo.auth.AuthService;
import com.example.demo.auth.CadastroRequest;
import com.example.demo.auth.LoginRequest;
import com.example.demo.auth.LoginResponse;
import com.example.demo.auth.UsuarioRepository;
import com.example.demo.dto.AmortizacaoResponse;
import com.example.demo.dto.BemResponse;
import com.example.demo.dto.FinanciamentoResponse;
import com.example.demo.dto.PerfilClienteResponse;
import com.example.demo.repository.BemRepository;
import com.example.demo.repository.FinanciamentoRepository;
import com.example.demo.service.DadosDemonstracaoService;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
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
        "app.demo.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:demo-migracao-unico;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class DemoMigracaoIntegrationTest {
    private final HttpClient http = HttpClient.newHttpClient();
    @Autowired ObjectMapper mapper;
    @Autowired Environment ambiente;
    @Autowired AuthService auth;
    @Autowired DadosDemonstracaoService demonstracao;
    @Autowired UsuarioRepository usuarios;
    @Autowired BemRepository bens;
    @Autowired FinanciamentoRepository financiamentos;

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

    private LoginResponse conta(String cpf, String email) {
        auth.cadastrar(new CadastroRequest("Cliente Teste", email, cpf, LocalDate.of(1994, 8, 12), "SenhaSegura2026", "SenhaSegura2026"));
        return auth.entrar(new LoginRequest(email, "SenhaSegura2026"));
    }

    private record Financiado(BemResponse bem, FinanciamentoResponse financiamento) {}

    private Financiado criar(LoginResponse titular, String tipo, String descricao, String categoria,
                            int valor, int entrada, int prazo) throws Exception {
        var perfil = ler(request("PUT", "/api/clientes/me", titular.token(), Map.of("renda", 50000)), PerfilClienteResponse.class);
        var bem = ler(request("POST", "/api/bens", titular.token(),
                Map.of("tipo", tipo, "descricao", descricao, "categoria", categoria, "valor", valor)), BemResponse.class);
        var f = ler(request("POST", "/api/financiamentos", titular.token(), Map.of("clienteId", perfil.id(),
                "bemId", bem.id(), "valorEntrada", entrada, "prazoMeses", prazo, "taxaJurosMensal", 1.5,
                "sistemaAmortizacao", "PRICE")), FinanciamentoResponse.class);
        return new Financiado(bem, f);
    }

    private FinanciamentoResponse consultar(LoginResponse usuario, FinanciamentoResponse financiamento) throws Exception {
        return ler(request("GET", "/api/financiamentos/" + financiamento.numeroSolicitacao(), usuario.token(), null), FinanciamentoResponse.class);
    }

    @Test
    void migracaoRemoveSomenteTresExemplosAntigosEPreservaDadosPessoaisEDeOutraConta() throws Exception {
        LoginResponse demo = conta(DadosDemonstracaoService.CPF, DadosDemonstracaoService.EMAIL);
        var usuario = usuarios.findById(demo.usuario().id()).orElseThrow();
        usuario.setDemonstracao(true);
        usuario.setVersaoDemonstracao(0);
        usuarios.save(usuario);
        Financiado corolla = criar(demo, "Corolla", "Toyota Corolla - exemplo aprovado e com parcela paga", "VEICULO", 80000, 20000, 12);
        Financiado fit = criar(demo, "Fit", "Honda Fit - exemplo com parcela em atraso", "VEICULO", 35000, 10000, 12);
        Financiado apartamento = criar(demo, "Apartamento", "Apartamento - exemplo de financiamento quitado", "IMOVEL", 200000, 170000, 3);
        Financiado pessoal = criar(demo, "Corolla", "Meu Corolla particular", "VEICULO", 40000, 15000, 12);
        FinanciamentoResponse pessoalAntes = consultar(demo, pessoal.financiamento());
        BemResponse semDescricao = ler(request("POST", "/api/bens", demo.token(),
                Map.of("tipo", "Corolla", "valor", 42000, "categoria", "VEICULO")), BemResponse.class);
        assertNull(semDescricao.descricao());

        // Uma antecipacao antiga cria um registro com FK, que tambem precisa ser removido na migracao.
        String base = "/api/financiamentos/" + corolla.financiamento().numeroSolicitacao() + "/amortizacoes";
        var previa = ler(request("POST", base + "/simular", demo.token(),
                Map.of("valor", 1000, "modalidade", "REDUZIR_PARCELA")), AmortizacaoResponse.class);
        ler(request("POST", base, demo.token(), Map.of("valor", previa.valor(), "modalidade", previa.modalidade(),
                "versaoEsperada", previa.versao(), "dataReferencia", previa.dataReferencia())), AmortizacaoResponse.class);

        LoginResponse outro = conta("52998224725", "outra.conta.migracao@example.com");
        Financiado deOutraConta = criar(outro, "Corolla", "Toyota Corolla - exemplo aprovado e com parcela paga", "VEICULO", 80000, 20000, 12);
        FinanciamentoResponse outroAntes = consultar(outro, deOutraConta.financiamento());

        demonstracao.carregar();
        assertEquals(2, usuarios.findById(demo.usuario().id()).orElseThrow().getVersaoDemonstracao());
        assertFalse(usuarios.findById(outro.usuario().id()).orElseThrow().isDemonstracao());
        for (Financiado antigo : new Financiado[]{corolla, fit, apartamento}) {
            assertFalse(bens.existsById(antigo.bem().id()));
            assertFalse(financiamentos.existsById(antigo.financiamento().numeroSolicitacao()));
            assertEquals(404, request("GET", "/api/financiamentos/" + antigo.financiamento().numeroSolicitacao(), demo.token(), null).statusCode());
        }
        assertEquals(pessoalAntes, consultar(demo, pessoal.financiamento()));
        assertEquals(outroAntes, consultar(outro, deOutraConta.financiamento()));
        assertTrue(bens.existsById(pessoal.bem().id()));
        assertTrue(bens.existsById(semDescricao.id()));
        assertTrue(bens.existsById(deOutraConta.bem().id()));

        BemResponse[] depois = ler(request("GET", "/api/bens", demo.token(), null), BemResponse[].class);
        assertEquals(3, depois.length); // Unico exemplo + dois bens pessoais, um sem descricao.
        BemResponse novoFit = Arrays.stream(depois).filter(b -> b.tipo().equals("Fit")).findFirst().orElseThrow();
        assertNotEquals(fit.bem().id(), novoFit.id());
        var emprestimos = ler(request("GET", "/api/financiamentos", demo.token(), null), FinanciamentoResponse[].class);
        assertEquals(2, emprestimos.length);
        var novoFinanciamento = Arrays.stream(emprestimos).filter(f -> f.bemId().equals(novoFit.id())).findFirst().orElseThrow();
        assertEquals(1, novoFinanciamento.parcelasAtrasadas());
        assertEquals(12, novoFinanciamento.parcelasPendentes());

        demonstracao.carregar();
        Set<Long> idsDepois = Arrays.stream(depois).map(BemResponse::id).collect(Collectors.toSet());
        assertEquals(idsDepois, Arrays.stream(ler(request("GET", "/api/bens", demo.token(), null), BemResponse[].class))
                .map(BemResponse::id).collect(Collectors.toSet()));
        assertEquals(2, ler(request("GET", "/api/financiamentos", demo.token(), null), FinanciamentoResponse[].class).length);
        assertEquals(1, ler(request("GET", "/api/bens", outro.token(), null), BemResponse[].class).length);
        assertEquals(outroAntes, consultar(outro, deOutraConta.financiamento()));
    }
}
