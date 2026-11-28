package com.example.demo;

import com.example.demo.auth.LoginResponse;
import com.example.demo.dto.AmortizacaoHistorico;
import com.example.demo.dto.AmortizacaoResponse;
import com.example.demo.dto.BemResponse;
import com.example.demo.dto.ContratoResponse;
import com.example.demo.dto.FinanciamentoResponse;
import com.example.demo.dto.ParcelaResponse;
import com.example.demo.dto.PerfilClienteResponse;
import com.example.demo.enums.StatusFinanciamento;
import com.example.demo.enums.StatusParcela;
import com.example.demo.repository.FinanciamentoRepository;
import com.example.demo.service.CalculoFinanceiro;
import com.example.demo.service.DadosDemonstracaoService;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import tools.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "app.demo.enabled=true",
        "spring.datasource.url=jdbc:h2:mem:demo-sessao;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class DemoSessaoIntegrationTest {
    private static final String DESCRICAO_EXEMPLO = "Honda Fit - exemplo com parcela em atraso";
    private static final String SENHA_PESSOAL = "SenhaPessoal2026";
    private static final String EMAIL_PESSOAL = "sessao.pessoal@example.com";
    private final HttpClient http = HttpClient.newHttpClient();
    @Autowired ObjectMapper mapper;
    @Autowired Environment ambiente;
    @Autowired DadosDemonstracaoService demonstracao;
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

    private LoginResponse login(String email, String senha) throws Exception {
        return ler(request("POST", "/api/auth/login", null, Map.of("email", email, "senha", senha)), LoginResponse.class);
    }

    private LoginResponse loginDemo() throws Exception {
        return login(DadosDemonstracaoService.EMAIL, DadosDemonstracaoService.SENHA);
    }

    private FinanciamentoResponse exemplo(String token) throws Exception {
        return Arrays.stream(ler(request("GET", "/api/financiamentos", token, null), FinanciamentoResponse[].class))
                .filter(f -> DESCRICAO_EXEMPLO.equals(f.bemDescricao())).findFirst().orElseThrow();
    }

    private FinanciamentoResponse buscar(String token, FinanciamentoResponse financiamento) throws Exception {
        return ler(request("GET", "/api/financiamentos/" + financiamento.numeroSolicitacao(), token, null), FinanciamentoResponse.class);
    }

    private ContratoResponse contrato(String token, FinanciamentoResponse financiamento) throws Exception {
        return ler(request("GET", "/api/financiamentos/" + financiamento.numeroSolicitacao() + "/contrato", token, null), ContratoResponse.class);
    }

    private ParcelaResponse[] parcelas(String token, FinanciamentoResponse financiamento) throws Exception {
        return ler(request("GET", "/api/financiamentos/" + financiamento.numeroSolicitacao() + "/parcelas", token, null), ParcelaResponse[].class);
    }

    private ParcelaResponse buscarParcela(String token, Long id) throws Exception {
        return ler(request("GET", "/api/parcelas/" + id, token, null), ParcelaResponse.class);
    }

    private ParcelaResponse pagar(String token, ParcelaResponse parcela) throws Exception {
        ler(request("POST", "/api/parcelas/" + parcela.id() + "/pagamentos", token,
                Map.of("valorPago", parcela.valorAtualizado())), ParcelaResponse.class);
        // A leitura apos persistir evita comparar apenas escalas de BigDecimal do POST e do banco.
        return buscarParcela(token, parcela.id());
    }

    private ParcelaResponse vencida(String token, FinanciamentoResponse financiamento) throws Exception {
        return Arrays.stream(parcelas(token, financiamento)).filter(p -> p.status() == StatusParcela.ATRASADA).findFirst().orElseThrow();
    }

    private void restaurado(String token, FinanciamentoResponse original, ContratoResponse contratoOriginal) throws Exception {
        var depois = exemplo(token);
        assertEquals(original.numeroSolicitacao(), depois.numeroSolicitacao());
        assertEquals(original.bemId(), depois.bemId());
        assertEquals(StatusFinanciamento.APROVADO, depois.status());
        assertEquals(0, depois.parcelasPagas());
        assertEquals(12, depois.parcelasPendentes());
        assertEquals(1, depois.parcelasAtrasadas());
        assertEquals(contratoOriginal, contrato(token, depois));
        ParcelaResponse[] cronograma = parcelas(token, depois);
        assertEquals(12, cronograma.length);
        assertEquals(1, Arrays.stream(cronograma).filter(p -> p.status() == StatusParcela.ATRASADA).count());
        assertEquals(11, Arrays.stream(cronograma).filter(p -> p.status() == StatusParcela.PENDENTE).count());
        assertEquals(CalculoFinanceiro.hoje().minusDays(10), vencida(token, depois).dataVencimento());
        assertTrue(Arrays.stream(cronograma).allMatch(p -> p.dataPagamento() == null && p.valorPago() == null));
    }

    @Test
    void pagamentoPermaneceNaMesmaSessaoMasSairEEntrarRestauraExemplo() throws Exception {
        LoginResponse acesso = loginDemo();
        var original = exemplo(acesso.token());
        var contratoOriginal = contrato(acesso.token(), original);
        var paga = pagar(acesso.token(), vencida(acesso.token(), original));
        assertEquals(StatusParcela.PAGA, paga.status());
        var depoisDoPagamento = buscar(acesso.token(), original);
        assertEquals(1, depoisDoPagamento.parcelasPagas());
        assertEquals(0, depoisDoPagamento.parcelasAtrasadas());

        for (int i = 0; i < 2; i++) {
            assertEquals(200, request("GET", "/api/auth/me", acesso.token(), null).statusCode());
            demonstracao.carregar();
            assertEquals(paga, buscarParcela(acesso.token(), paga.id()));
            assertEquals(depoisDoPagamento, buscar(acesso.token(), original));
        }
        assertEquals(204, request("POST", "/api/auth/logout", acesso.token(), null).statusCode());
        assertEquals(401, request("GET", "/api/auth/me", acesso.token(), null).statusCode());
        LoginResponse novo = loginDemo();
        restaurado(novo.token(), original, contratoOriginal);
        assertNotEquals(paga.id(), vencida(novo.token(), original).id());
    }

    @Test
    void novoLoginDemoSemSairTambemRestauraEInvalidaAcessoAnterior() throws Exception {
        LoginResponse acesso = loginDemo();
        var original = exemplo(acesso.token());
        var contratoOriginal = contrato(acesso.token(), original);
        pagar(acesso.token(), vencida(acesso.token(), original));
        LoginResponse novo = loginDemo();
        assertNotEquals(acesso.token(), novo.token());
        assertEquals(401, request("GET", "/api/auth/me", acesso.token(), null).statusCode());
        assertEquals(401, request("GET", "/api/financiamentos", acesso.token(), null).statusCode());
        restaurado(novo.token(), original, contratoOriginal);
    }

    @Test
    void primeiroLoginDeVersaoLegadaIdentificaExemploSemMarcadorERestauraComMesmoId() throws Exception {
        LoginResponse acesso = loginDemo();
        var original = exemplo(acesso.token());
        var contratoOriginal = contrato(acesso.token(), original);
        var paga = pagar(acesso.token(), vencida(acesso.token(), original));
        assertEquals(1, buscar(acesso.token(), original).parcelasPagas());

        // A versao anterior persistia o exemplo sem a nova coluna de identificacao.
        var legado = financiamentos.findById(original.numeroSolicitacao()).orElseThrow();
        legado.setExemploDemonstracao(false);
        financiamentos.saveAndFlush(legado);
        assertFalse(financiamentos.findById(original.numeroSolicitacao()).orElseThrow().isExemploDemonstracao());

        LoginResponse novo = loginDemo();
        restaurado(novo.token(), original, contratoOriginal);
        assertTrue(financiamentos.findById(original.numeroSolicitacao()).orElseThrow().isExemploDemonstracao());
        assertEquals(401, request("GET", "/api/auth/me", acesso.token(), null).statusCode());
        assertEquals(404, request("GET", "/api/parcelas/" + paga.id(), novo.token(), null).statusCode());
    }

    @Test
    void senhaErradaNaoRestauraExemploNemRevogaSessaoValida() throws Exception {
        LoginResponse acesso = loginDemo();
        var original = exemplo(acesso.token());
        var paga = pagar(acesso.token(), vencida(acesso.token(), original));
        var depoisDoPagamento = buscar(acesso.token(), original);
        assertEquals(401, request("POST", "/api/auth/login", null,
                Map.of("email", DadosDemonstracaoService.EMAIL, "senha", "SenhaErrada2026")).statusCode());
        assertEquals(200, request("GET", "/api/auth/me", acesso.token(), null).statusCode());
        assertEquals(paga, buscarParcela(acesso.token(), paga.id()));
        assertEquals(depoisDoPagamento, buscar(acesso.token(), original));
    }

    private FinanciamentoResponse criarFinanciamentoPessoal(String token, String descricao) throws Exception {
        var perfil = ler(request("PUT", "/api/clientes/me", token, Map.of("renda", 50000)), PerfilClienteResponse.class);
        var bem = ler(request("POST", "/api/bens", token,
                Map.of("tipo", "Equipamento", "descricao", descricao, "valor", 20000, "categoria", "OUTROS")), BemResponse.class);
        return ler(request("POST", "/api/financiamentos", token, Map.of("clienteId", perfil.id(), "bemId", bem.id(),
                "valorEntrada", 5000, "prazoMeses", 12, "taxaJurosMensal", 1.5, "sistemaAmortizacao", "PRICE")), FinanciamentoResponse.class);
    }

    @Test
    void contasPessoaisMantemPagamentosEVariasSessoesMesmoAposNovoLogin() throws Exception {
        assertEquals(201, request("POST", "/api/auth/register", null, Map.of("nome", "Cliente Pessoal",
                "cpf", "52998224725", "dataNascimento", "1994-08-12", "email", EMAIL_PESSOAL,
                "senha", SENHA_PESSOAL, "confirmarSenha", SENHA_PESSOAL)).statusCode());
        LoginResponse a = login(EMAIL_PESSOAL, SENHA_PESSOAL);
        var financiamento = criarFinanciamentoPessoal(a.token(), "Bem pessoal sem reset");
        var paga = pagar(a.token(), parcelas(a.token(), financiamento)[0]);
        var depoisDoPagamento = buscar(a.token(), financiamento);

        LoginResponse b = login(EMAIL_PESSOAL, SENHA_PESSOAL);
        assertEquals(200, request("GET", "/api/auth/me", a.token(), null).statusCode());
        assertEquals(paga, buscarParcela(b.token(), paga.id()));
        assertEquals(depoisDoPagamento, buscar(b.token(), financiamento));
        assertEquals(204, request("POST", "/api/auth/logout", a.token(), null).statusCode());
        assertEquals(401, request("GET", "/api/auth/me", a.token(), null).statusCode());

        LoginResponse c = login(EMAIL_PESSOAL, SENHA_PESSOAL);
        assertEquals(200, request("GET", "/api/auth/me", b.token(), null).statusCode());
        assertEquals(paga, buscarParcela(c.token(), paga.id()));
        assertEquals(depoisDoPagamento, buscar(c.token(), financiamento));
    }

    private void amortizar(String token, FinanciamentoResponse financiamento, Object valor) throws Exception {
        String base = "/api/financiamentos/" + financiamento.numeroSolicitacao() + "/amortizacoes";
        var previa = ler(request("POST", base + "/simular", token,
                Map.of("valor", valor, "modalidade", "REDUZIR_PRAZO")), AmortizacaoResponse.class);
        ler(request("POST", base, token, Map.of("valor", previa.valor(), "modalidade", previa.modalidade(),
                "versaoEsperada", previa.versao(), "dataReferencia", previa.dataReferencia())), AmortizacaoResponse.class);
    }

    @Test
    void novoLoginLimpaAmortizacoesEQuitacaoSomenteDoExemploDemarcado() throws Exception {
        LoginResponse acesso = loginDemo();
        var original = exemplo(acesso.token());
        var contratoOriginal = contrato(acesso.token(), original);
        var pessoal = criarFinanciamentoPessoal(acesso.token(), "Bem pessoal dentro da conta demonstrativa");
        var pessoalPaga = pagar(acesso.token(), parcelas(acesso.token(), pessoal)[0]);
        var pessoalAntes = buscar(acesso.token(), pessoal);
        pagar(acesso.token(), vencida(acesso.token(), original));
        amortizar(acesso.token(), original, 1000);
        var aposAmortizar = buscar(acesso.token(), original);
        amortizar(acesso.token(), original, aposAmortizar.saldoDevedor());
        assertEquals(StatusFinanciamento.QUITADO, buscar(acesso.token(), original).status());
        String historico = "/api/financiamentos/" + original.numeroSolicitacao() + "/amortizacoes";
        assertEquals(2, ler(request("GET", historico, acesso.token(), null), AmortizacaoHistorico[].class).length);

        LoginResponse novo = loginDemo();
        restaurado(novo.token(), original, contratoOriginal);
        assertEquals(0, ler(request("GET", historico, novo.token(), null), AmortizacaoHistorico[].class).length);
        assertEquals(pessoalAntes, buscar(novo.token(), pessoal));
        assertEquals(pessoalPaga, buscarParcela(novo.token(), pessoalPaga.id()));
        assertEquals(200, request("GET", "/api/bens/" + pessoal.bemId(), novo.token(), null).statusCode());
    }
}
