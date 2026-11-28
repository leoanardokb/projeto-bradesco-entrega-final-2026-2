package com.example.demo;

import com.example.demo.auth.AuthService;
import com.example.demo.auth.CadastroRequest;
import com.example.demo.auth.LoginRequest;
import com.example.demo.auth.LoginResponse;
import com.example.demo.dto.BemResponse;
import com.example.demo.dto.ClienteResponse;
import com.example.demo.dto.FinanciamentoResponse;
import com.example.demo.dto.ParcelaResponse;
import com.example.demo.dto.PerfilClienteResponse;
import com.example.demo.config.MigracaoProprietarioBens;
import com.example.demo.enums.StatusFinanciamento;
import com.example.demo.repository.BemRepository;
import com.example.demo.repository.FinanciamentoRepository;
import com.example.demo.repository.ParcelaRepository;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:privacidade-atraso;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class PrivacidadeEAtrasoIntegrationTest {
    private static final AtomicInteger SEQUENCIA_CPF = new AtomicInteger(100000000);
    private static final String SENHA = "SenhaSegura2026";
    private final HttpClient http = HttpClient.newHttpClient();

    @Autowired AuthService auth;
    @Autowired ObjectMapper mapper;
    @Autowired Environment ambiente;
    @Autowired ParcelaRepository parcelas;
    @Autowired FinanciamentoRepository financiamentos;
    @Autowired BemRepository bens;
    @Autowired MigracaoProprietarioBens migracao;

    private LoginResponse conta() {
        String cpf = cpfValido(SEQUENCIA_CPF.incrementAndGet());
        String email = "privacidade." + cpf + "@example.com";
        auth.cadastrar(new CadastroRequest("Cliente Teste", email, cpf, LocalDate.of(1994, 8, 12), SENHA, SENHA));
        return auth.entrar(new LoginRequest(email, SENHA));
    }

    private static String cpfValido(int sequencia) {
        StringBuilder numeros = new StringBuilder(String.format("%09d", sequencia));
        for (int tamanho = 9; tamanho <= 10; tamanho++) {
            int soma = 0;
            for (int i = 0; i < tamanho; i++) soma += (numeros.charAt(i) - '0') * (tamanho + 1 - i);
            int digito = soma * 10 % 11;
            numeros.append(digito == 10 ? 0 : digito);
        }
        return numeros.toString();
    }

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

    private JsonNode json(HttpResponse<byte[]> resposta) throws Exception {
        assertEquals(200, resposta.statusCode(), () -> new String(resposta.body(), StandardCharsets.UTF_8));
        return mapper.readTree(resposta.body());
    }

    private ClienteResponse cadastrarRenda(LoginResponse usuario) throws Exception {
        ler(request("PUT", "/api/clientes/me", usuario.token(), Map.of("renda", 24000)), PerfilClienteResponse.class);
        return ler(request("GET", "/api/clientes", usuario.token(), null), ClienteResponse[].class)[0];
    }

    private Map<String, Object> corpoBem(String descricao) {
        return Map.of("tipo", "Equipamento", "descricao", descricao, "valor", 14000, "categoria", "OUTROS");
    }

    private FinanciamentoResponse emprestimo(LoginResponse usuario) throws Exception {
        ClienteResponse cliente = cadastrarRenda(usuario);
        BemResponse bem = ler(request("POST", "/api/bens", usuario.token(), corpoBem("Bem do titular")), BemResponse.class);
        FinanciamentoResponse financiamento = ler(request("POST", "/api/financiamentos", usuario.token(),
                proposta(cliente.id(), bem.id())), FinanciamentoResponse.class);
        assertEquals(StatusFinanciamento.APROVADO, financiamento.status());
        assertEquals(0, new BigDecimal("1000.00").compareTo(financiamento.valorParcela()));
        return financiamento;
    }

    private Map<String, Object> proposta(Long clienteId, Long bemId) {
        return Map.of("clienteId", clienteId, "bemId", bemId, "valorEntrada", 2000,
                "prazoMeses", 12, "taxaJurosMensal", 0, "sistemaAmortizacao", "PRICE");
    }

    private ParcelaResponse[] cronograma(LoginResponse usuario, FinanciamentoResponse financiamento) throws Exception {
        return ler(request("GET", "/api/financiamentos/" + financiamento.numeroSolicitacao() + "/parcelas",
                usuario.token(), null), ParcelaResponse[].class);
    }

    private void dinheiro(JsonNode resposta, String campo, String esperado) {
        assertNotNull(resposta.get(campo), campo);
        assertEquals(0, new BigDecimal(esperado).compareTo(new BigDecimal(resposta.get(campo).asText())), campo);
    }

    @Test
    void bensSaoDoTitularEmTodasAsRotasMesmoAoTrocarDeUsuario() throws Exception {
        LoginResponse a = conta();
        LoginResponse b = conta();
        ClienteResponse clienteA = cadastrarRenda(a);
        ClienteResponse clienteB = cadastrarRenda(b);
        BemResponse bemA = ler(request("POST", "/api/bens", a.token(), corpoBem("Bem exclusivo de A")), BemResponse.class);

        var tentativaDonoForjado = new HashMap<>(corpoBem("Bem exclusivo de B"));
        tentativaDonoForjado.put("proprietarioId", a.usuario().id());
        tentativaDonoForjado.put("proprietario", Map.of("id", a.usuario().id(), "cpf", a.usuario().cpf()));
        BemResponse bemB = ler(request("POST", "/api/bens", b.token(), tentativaDonoForjado), BemResponse.class);

        assertEquals(1, ler(request("GET", "/api/bens", a.token(), null), BemResponse[].class).length);
        assertEquals(bemA.id(), ler(request("GET", "/api/bens", a.token(), null), BemResponse[].class)[0].id());
        assertEquals(1, ler(request("GET", "/api/bens", b.token(), null), BemResponse[].class).length);
        assertEquals(bemB.id(), ler(request("GET", "/api/bens", b.token(), null), BemResponse[].class)[0].id());
        assertEquals(404, request("GET", "/api/bens/" + bemA.id(), b.token(), null).statusCode());
        assertEquals(404, request("PUT", "/api/bens/" + bemA.id(), b.token(), corpoBem("Tentativa de editar A")).statusCode());
        assertEquals(404, request("GET", "/api/bens/" + bemB.id(), a.token(), null).statusCode());
        assertEquals(401, request("GET", "/api/bens", null, null).statusCode());

        var simulacao = Map.of("bemId", bemA.id(), "valorEntrada", 2000, "prazoMeses", 12, "taxaJurosMensal", 0);
        assertEquals(404, request("POST", "/api/simulacoes", b.token(), simulacao).statusCode());
        assertEquals(404, request("POST", "/api/financiamentos", b.token(), proposta(clienteB.id(), bemA.id())).statusCode());
        assertEquals(200, request("POST", "/api/simulacoes", a.token(), simulacao).statusCode());

        BemResponse alterado = ler(request("PUT", "/api/bens/" + bemA.id(), a.token(), corpoBem("Alteracao autorizada")), BemResponse.class);
        assertEquals("Alteracao autorizada", alterado.descricao());
        assertEquals("Bem exclusivo de B", ler(request("GET", "/api/bens/" + bemB.id(), b.token(), null), BemResponse.class).descricao());

        assertEquals(204, request("POST", "/api/auth/logout", a.token(), null).statusCode());
        assertEquals(401, request("GET", "/api/bens", a.token(), null).statusCode());
        LoginResponse novaSessao = auth.entrar(new LoginRequest(a.usuario().email(), SENHA));
        assertEquals(bemA.id(), ler(request("GET", "/api/bens", novaSessao.token(), null), BemResponse[].class)[0].id());
        assertEquals(bemB.id(), ler(request("GET", "/api/bens", b.token(), null), BemResponse[].class)[0].id());
        assertNotEquals(clienteA.id(), clienteB.id());
    }

    @Test
    void atrasoAplicaMultaUnicaEMoraSimplesSemAlterarFinanciamentoOuParcela() throws Exception {
        LoginResponse titular = conta();
        FinanciamentoResponse financiamento = emprestimo(titular);
        ParcelaResponse parcela = cronograma(titular, financiamento)[0];
        String endpoint = "/api/parcelas/" + parcela.id() + "/simulacao-atraso";
        FinanciamentoResponse antes = ler(request("GET", "/api/financiamentos/" + financiamento.numeroSolicitacao(),
                titular.token(), null), FinanciamentoResponse.class);

        JsonNode noVencimento = json(request("POST", endpoint, titular.token(), Map.of("diasAtraso", 0)));
        dinheiro(noVencimento, "valorOriginal", "1000.00");
        dinheiro(noVencimento, "multa", "0.00");
        dinheiro(noVencimento, "jurosMora", "0.00");
        dinheiro(noVencimento, "valorTotal", "1000.00");

        JsonNode umDia = json(request("POST", endpoint, titular.token(), Map.of("diasAtraso", 1)));
        dinheiro(umDia, "multa", "20.00");
        dinheiro(umDia, "jurosMora", "0.33");
        dinheiro(umDia, "valorTotal", "1020.33");

        JsonNode trintaDias = json(request("POST", endpoint, titular.token(), Map.of("diasAtraso", 30)));
        dinheiro(trintaDias, "multa", "20.00");
        dinheiro(trintaDias, "jurosMora", "9.90");
        dinheiro(trintaDias, "valorTotal", "1029.90");
        dinheiro(trintaDias, "taxaMultaPercentual", "2");
        dinheiro(trintaDias, "taxaMoraDiariaPercentual", "0.033");
        assertEquals(parcela.id().longValue(), trintaDias.get("parcelaId").asLong());
        assertEquals(parcela.numero().intValue(), trintaDias.get("numero").asInt());
        assertEquals(parcela.dataVencimento().toString(), trintaDias.get("dataVencimento").asText());
        assertEquals(parcela.dataVencimento().plusDays(30).toString(), trintaDias.get("dataPagamentoSimulada").asText());

        assertEquals(parcela, ler(request("GET", "/api/parcelas/" + parcela.id(), titular.token(), null), ParcelaResponse.class));
        assertEquals(antes, ler(request("GET", "/api/financiamentos/" + financiamento.numeroSolicitacao(), titular.token(), null), FinanciamentoResponse.class));
        assertEquals(12, cronograma(titular, financiamento).length);
        assertEquals(0, ler(request("GET", "/api/financiamentos/" + financiamento.numeroSolicitacao(), titular.token(), null), FinanciamentoResponse.class).parcelasPagas());
    }

    @Test
    void simulacaoDeAtrasoValidaDiasEExigeTitularAutenticado() throws Exception {
        LoginResponse titular = conta();
        LoginResponse estranho = conta();
        FinanciamentoResponse financiamento = emprestimo(titular);
        ParcelaResponse parcela = cronograma(titular, financiamento)[0];
        String endpoint = "/api/parcelas/" + parcela.id() + "/simulacao-atraso";

        assertEquals(401, request("POST", endpoint, null, Map.of("diasAtraso", 10)).statusCode());
        assertEquals(404, request("POST", endpoint, estranho.token(), Map.of("diasAtraso", 10)).statusCode());
        assertEquals(400, request("POST", endpoint, titular.token(), Map.of()).statusCode());
        assertEquals(400, request("POST", endpoint, titular.token(), Map.of("diasAtraso", -1)).statusCode());
        assertEquals(400, request("POST", endpoint, titular.token(), Map.of("diasAtraso", 3651)).statusCode());
        assertEquals(400, request("POST", endpoint, titular.token(), Map.of("diasAtraso", 1.5)).statusCode());
        assertEquals(400, request("POST", endpoint, titular.token(), Map.of("diasAtraso", "abc")).statusCode());
        assertEquals(200, request("POST", endpoint, titular.token(), Map.of("diasAtraso", 3650)).statusCode());
    }

    @Test
    void atrasoNaoAceitaParcelaPagaInativaOuFinanciamentoForaDeAndamento() throws Exception {
        LoginResponse titular = conta();
        FinanciamentoResponse financiamento = emprestimo(titular);
        ParcelaResponse[] cronograma = cronograma(titular, financiamento);
        ParcelaResponse primeira = cronograma[0];
        ler(request("POST", "/api/parcelas/" + primeira.id() + "/pagamentos", titular.token(),
                Map.of("valorPago", primeira.valorAtualizado())), ParcelaResponse.class);
        assertEquals(400, request("POST", "/api/parcelas/" + primeira.id() + "/simulacao-atraso",
                titular.token(), Map.of("diasAtraso", 30)).statusCode());

        var substituida = parcelas.findById(cronograma[1].id()).orElseThrow();
        substituida.setAtiva(false);
        parcelas.save(substituida);
        int statusInativa = request("POST", "/api/parcelas/" + substituida.getId() + "/simulacao-atraso",
                titular.token(), Map.of("diasAtraso", 30)).statusCode();
        assertTrue(statusInativa == 400 || statusInativa == 404, "Parcela inativa deve ser recusada");

        var foraDeAndamento = financiamentos.findById(financiamento.numeroSolicitacao()).orElseThrow();
        foraDeAndamento.setStatus(StatusFinanciamento.EM_ANALISE);
        financiamentos.save(foraDeAndamento);
        assertEquals(400, request("POST", "/api/parcelas/" + cronograma[2].id() + "/simulacao-atraso",
                titular.token(), Map.of("diasAtraso", 30)).statusCode());
    }

    @Test
    void migracaoSoAtribuiBensComUmUnicoTitularEPermaneceIdempotente() throws Exception {
        LoginResponse a = conta();
        LoginResponse b = conta();
        FinanciamentoResponse unico = emprestimo(a);
        FinanciamentoResponse compartilhadoA = emprestimo(a);
        FinanciamentoResponse compartilhadoB = emprestimo(b);
        BemResponse semHistorico = ler(request("POST", "/api/bens", a.token(), corpoBem("Sem dono identificavel")), BemResponse.class);

        // Reproduz o catalogo antigo: um mesmo bem era usado por titulares distintos.
        var financiamentoB = financiamentos.findById(compartilhadoB.numeroSolicitacao()).orElseThrow();
        financiamentoB.setBem(bens.findById(compartilhadoA.bemId()).orElseThrow());
        financiamentos.save(financiamentoB);
        for (Long id : new Long[]{unico.bemId(), compartilhadoA.bemId(), semHistorico.id()}) {
            var legado = bens.findById(id).orElseThrow();
            legado.setProprietario(null);
            bens.save(legado);
        }

        migracao.run(null);
        migracao.run(null);

        assertEquals(a.usuario().id(), bens.findById(unico.bemId()).orElseThrow().getProprietario().getId());
        assertNull(bens.findById(compartilhadoA.bemId()).orElseThrow().getProprietario());
        assertNull(bens.findById(semHistorico.id()).orElseThrow().getProprietario());
        BemResponse[] bensA = ler(request("GET", "/api/bens", a.token(), null), BemResponse[].class);
        assertEquals(1, bensA.length);
        assertEquals(unico.bemId(), bensA[0].id());
        for (Long oculto : new Long[]{compartilhadoA.bemId(), semHistorico.id()}) {
            assertEquals(404, request("GET", "/api/bens/" + oculto, a.token(), null).statusCode());
            assertEquals(404, request("GET", "/api/bens/" + oculto, b.token(), null).statusCode());
        }
        assertEquals(404, request("GET", "/api/bens/" + unico.bemId(), b.token(), null).statusCode());
        assertEquals(200, request("GET", "/api/financiamentos/" + unico.numeroSolicitacao(), a.token(), null).statusCode());
        assertEquals(200, request("GET", "/api/financiamentos/" + compartilhadoB.numeroSolicitacao(), b.token(), null).statusCode());
    }
}
