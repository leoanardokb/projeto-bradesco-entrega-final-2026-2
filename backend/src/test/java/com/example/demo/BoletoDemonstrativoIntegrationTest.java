package com.example.demo;

import com.example.demo.auth.*;
import com.example.demo.dto.*;
import com.example.demo.entity.Parcela;
import com.example.demo.enums.*;
import com.example.demo.repository.FinanciamentoRepository;
import com.example.demo.repository.ParcelaRepository;
import com.example.demo.service.CalculoFinanceiro;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import tools.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:boletos_demonstrativos;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"})
class BoletoDemonstrativoIntegrationTest {
    @Autowired AuthService auth;
    @Autowired ObjectMapper mapper;
    @Autowired Environment environment;
    @Autowired ParcelaRepository parcelas;
    @Autowired FinanciamentoRepository financiamentos;
    private final HttpClient http = HttpClient.newHttpClient();
    private LoginResponse titular;
    private LoginResponse outra;

    @BeforeAll
    void contas() {
        titular = conta("Marina São José", "52998224725", "marina.boleto@example.com");
        outra = conta("Paulo Silva", "11144477735", "paulo.boleto@example.com");
    }

    @Test
    void pdfAntecipadoIdentificaParcelaContratoEDescontoSemRegistrarPagamento() throws Exception {
        var financiamento = emprestimo("1.50");
        var parcela = listaParcelas(financiamento)[0];
        var contrato = ler(request("GET", "/api/financiamentos/" + financiamento.numeroSolicitacao() + "/contrato",
                titular.token(), null), ContratoResponse.class);
        var antes = snapshot(parcela.id());
        assertTrue(parcela.valorAtualizado().compareTo(parcela.valorOriginal()) < 0);

        var resposta = request("GET", boleto(parcela.id()), titular.token(), null);
        String texto = textoPdf(resposta);
        assertTrue(texto.contains("BOLETO DEMONSTRATIVO"));
        assertTrue(texto.contains("SEM VALIDADE PARA PAGAMENTO"));
        assertTrue(texto.contains("Marina São José"));
        assertTrue(texto.contains("529.982.247-25"));
        assertTrue(texto.contains(contrato.numeroContrato()));
        assertTrue(texto.contains("Parcela: " + parcela.numero()));
        assertTrue(texto.contains("Vencimento original: " + data(parcela.dataVencimento())));
        assertTrue(texto.contains("Emissão e cálculo: " + data(CalculoFinanceiro.hoje())));
        assertTrue(texto.contains("Valor original da parcela: " + reais(parcela.valorOriginal())));
        assertTrue(texto.contains("Desconto por antecipação: " + reais(parcela.valorOriginal().subtract(parcela.valorAtualizado()))));
        assertTrue(texto.contains("Valor atualizado na emissão: " + reais(parcela.valorAtualizado())));
        assertTrue(texto.contains("Multa única por atraso (2%): R$ 0,00"));
        assertTrue(texto.contains("Mora simples (0,033% por dia): R$ 0,00"));
        assertTrue(texto.contains("Sem código de barras, linha digitável ou chave Pix"));
        assertEquals(antes, snapshot(parcela.id()));

        assertEquals(401, request("GET", boleto(parcela.id()), null, null).statusCode());
        assertEquals(404, request("GET", boleto(parcela.id()), outra.token(), null).statusCode());
        assertEquals(404, request("GET", boleto(Long.MAX_VALUE), titular.token(), null).statusCode());
    }

    @Test
    void pdfVencidoUsaMultaEMoraDoPagamentoSemAlterarStatusOuSaldo() throws Exception {
        var financiamento = emprestimo("0");
        var primeira = listaParcelas(financiamento)[0];
        var parcela = parcelas.findById(primeira.id()).orElseThrow();
        assertEquals(0, new BigDecimal("1000.00").compareTo(parcela.getValorOriginal()));
        parcela.setDataVencimento(CalculoFinanceiro.hoje().minusDays(10));
        parcela.setStatus(StatusParcela.PENDENTE);
        parcelas.save(parcela);
        var antes = snapshot(parcela.getId());

        String texto = textoPdf(request("GET", boleto(parcela.getId()), titular.token(), null));
        assertTrue(texto.contains("Dias de atraso na emissão: 10"));
        assertTrue(texto.contains("Multa única por atraso (2%): R$ 20,00"));
        assertTrue(texto.contains("Mora simples (0,033% por dia): R$ 3,30"));
        assertTrue(texto.contains("Desconto por antecipação: R$ 0,00"));
        assertTrue(texto.contains("Valor atualizado na emissão: R$ 1.023,30"));
        assertEquals(antes, snapshot(parcela.getId()));
    }

    @Test
    void recusaParcelasPagasInativasEFinanciamentoForaDeAndamento() throws Exception {
        var financiamento = emprestimo("0");
        var plano = listaParcelas(financiamento);
        ler(request("POST", "/api/parcelas/" + plano[0].id() + "/pagamentos", titular.token(),
                Map.of("valorPago", plano[0].valorAtualizado())), ParcelaResponse.class);
        assertEquals(400, request("GET", boleto(plano[0].id()), titular.token(), null).statusCode());

        var inativa = parcelas.findById(plano[1].id()).orElseThrow();
        inativa.setAtiva(false);
        parcelas.save(inativa);
        var antes = snapshot(inativa.getId());
        assertEquals(400, request("GET", boleto(inativa.getId()), titular.token(), null).statusCode());
        assertEquals(antes, snapshot(inativa.getId()));
        assertEquals(404, request("GET", boleto(inativa.getId()), outra.token(), null).statusCode());

        var registro = financiamentos.findByNumeroSolicitacaoAndCliente_Cpf(financiamento.numeroSolicitacao(), titular.usuario().cpf()).orElseThrow();
        registro.setStatus(StatusFinanciamento.REPROVADO);
        financiamentos.save(registro);
        assertEquals(400, request("GET", boleto(plano[2].id()), titular.token(), null).statusCode());
    }

    private LoginResponse conta(String nome, String cpf, String email) {
        auth.cadastrar(new CadastroRequest(nome, email, cpf, LocalDate.of(1994, 8, 12), "SenhaSegura2026", "SenhaSegura2026"));
        return auth.entrar(new LoginRequest(email, "SenhaSegura2026"));
    }

    private FinanciamentoResponse emprestimo(String taxa) throws Exception {
        var perfil = ler(request("PUT", "/api/clientes/me", titular.token(), Map.of("renda", 24000)), PerfilClienteResponse.class);
        var bem = ler(request("POST", "/api/bens", titular.token(), Map.of("tipo", "Veículo boleto", "descricao", "Carro de teste",
                "valor", 14000, "categoria", "VEICULO")), BemResponse.class);
        var f = ler(request("POST", "/api/financiamentos", titular.token(), Map.of("clienteId", perfil.id(), "bemId", bem.id(),
                "valorEntrada", 2000, "prazoMeses", 12, "taxaJurosMensal", new BigDecimal(taxa), "sistemaAmortizacao", "PRICE")), FinanciamentoResponse.class);
        assertEquals(StatusFinanciamento.APROVADO, f.status());
        return f;
    }

    private ParcelaResponse[] listaParcelas(FinanciamentoResponse financiamento) throws Exception {
        return ler(request("GET", "/api/financiamentos/" + financiamento.numeroSolicitacao() + "/parcelas", titular.token(), null), ParcelaResponse[].class);
    }

    private Estado snapshot(Long id) {
        Parcela p = parcelas.findById(id).orElseThrow();
        var f = p.getFinanciamento();
        return new Estado(p.getStatus(), p.getDataVencimento(), p.getDataPagamento(), p.getValorPago(), p.getDescontoAntecipacao(),
                p.isAtiva(), f.getStatus(), f.getVersao(), f.getSaldoDevedor());
    }

    private record Estado(StatusParcela status, LocalDate vencimento, LocalDate pagamento, BigDecimal valorPago,
                         BigDecimal desconto, boolean ativa, StatusFinanciamento financiamento, long versao, BigDecimal saldo) {}

    private HttpResponse<byte[]> request(String metodo, String path, String token, Object corpo) throws Exception {
        var r = HttpRequest.newBuilder(URI.create("http://localhost:" + environment.getProperty("local.server.port") + path))
                .header("Content-Type", "application/json");
        if (token != null) r.header("Authorization", "Bearer " + token);
        r.method(metodo, corpo == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(corpo)));
        return http.send(r.build(), HttpResponse.BodyHandlers.ofByteArray());
    }

    private <T> T ler(HttpResponse<byte[]> resposta, Class<T> tipo) {
        assertTrue(resposta.statusCode() >= 200 && resposta.statusCode() < 300, new String(resposta.body()));
        return mapper.readValue(resposta.body(), tipo);
    }

    private String textoPdf(HttpResponse<byte[]> resposta) throws Exception {
        assertEquals(200, resposta.statusCode(), new String(resposta.body()));
        assertTrue(resposta.headers().firstValue("Content-Type").orElse("").contains("application/pdf"));
        assertTrue(resposta.headers().firstValue("Content-Disposition").orElse("").contains("boleto-demonstrativo-parcela-"));
        assertTrue(resposta.headers().firstValue("Cache-Control").orElse("").contains("no-store"));
        try (var documento = Loader.loadPDF(resposta.body())) {
            return new PDFTextStripper().getText(documento).replace('\u00a0', ' ');
        }
    }

    private String data(LocalDate data) { return data.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")); }
    private String reais(BigDecimal valor) {
        return java.text.NumberFormat.getCurrencyInstance(java.util.Locale.forLanguageTag("pt-BR")).format(valor).replace('\u00a0', ' ');
    }
    private String boleto(Long id) { return "/api/parcelas/" + id + "/boleto/pdf"; }
}
