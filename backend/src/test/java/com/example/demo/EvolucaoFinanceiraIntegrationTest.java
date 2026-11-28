package com.example.demo;
import com.example.demo.auth.*;
import com.example.demo.dto.*;
import com.example.demo.repository.ParcelaRepository;
import com.example.demo.service.CalculoFinanceiro;
import java.math.*;
import java.net.*;
import java.net.http.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import tools.jackson.databind.ObjectMapper;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties={"spring.datasource.url=jdbc:h2:mem:evolucao;DB_CLOSE_DELAY=-1","spring.jpa.hibernate.ddl-auto=create-drop"})
class EvolucaoFinanceiraIntegrationTest {
 @Autowired AuthService auth;@Autowired ObjectMapper mapper;@Autowired Environment env;@Autowired ParcelaRepository parcelas;
 final HttpClient http=HttpClient.newHttpClient();
 LoginResponse conta(String nome,String cpf,String email){auth.cadastrar(new CadastroRequest(nome,email,cpf,LocalDate.of(1994,8,12),"SenhaSegura2026","SenhaSegura2026"));return auth.entrar(new LoginRequest(email,"SenhaSegura2026"));}
 HttpResponse<byte[]> request(String metodo,String path,String token,Object body)throws Exception{
  var r=HttpRequest.newBuilder(URI.create("http://localhost:"+env.getProperty("local.server.port")+path)).header("Content-Type","application/json");if(token!=null)r.header("Authorization","Bearer "+token);
  r.method(metodo,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)));return http.send(r.build(),HttpResponse.BodyHandlers.ofByteArray());
 }
 <T>T ler(HttpResponse<byte[]> r,Class<T> tipo)throws Exception{assertTrue(r.statusCode()>=200&&r.statusCode()<300,new String(r.body()));return mapper.readValue(r.body(),tipo);}
 FinanciamentoResponse emprestimo(LoginResponse u,String sistema)throws Exception{
  ler(request("PUT","/api/clientes/me",u.token(),Map.of("renda",24000)),PerfilClienteResponse.class);
  var c=ler(request("GET","/api/clientes",u.token(),null),ClienteResponse[].class)[0];
  var b=ler(request("POST","/api/bens",u.token(),Map.of("tipo","Corolla","descricao","Veículo São José","valor",20000,"categoria","VEICULO","detalhes",Map.of("tipoVeiculo","Carro","marca","Toyota","modelo","Corolla","ano",2026,"condicao","NOVO"))),BemResponse.class);
  return ler(request("POST","/api/financiamentos",u.token(),Map.of("clienteId",c.id(),"bemId",b.id(),"valorEntrada",5000,"prazoMeses",24,"taxaJurosMensal",1.5,"sistemaAmortizacao",sistema)),FinanciamentoResponse.class);
 }
 Map<String,Object> confirmar(AmortizacaoResponse a){return Map.of("valor",a.valor(),"modalidade",a.modalidade(),"versaoEsperada",a.versao(),"dataReferencia",a.dataReferencia());}
 @Test void perfilPagamentoAmortizacaoHistoricoEPdfComIsolamento()throws Exception{
  var u=conta("Camila Silva","52998224725","camila.evolucao@example.com");var outra=conta("Pedro Lima","11144477735","pedro.evolucao@example.com");
  var perfil=ler(request("PUT","/api/clientes/me/perfil",u.token(),Map.of("email","camila.nova@example.com","renda",24000,"telefone","(11) 99999-9999","nome","Outro Nome","cpf","11144477735","dataNascimento","2000-01-01")),PerfilClienteResponse.class);
  assertEquals("Camila Silva",perfil.nome());assertEquals("52998224725",perfil.cpf());assertEquals("11999999999",perfil.telefone());
  assertEquals("camila.nova@example.com",auth.identificar(u.token()).email());
  assertEquals(400,request("PUT","/api/clientes/me/perfil",u.token(),Map.of("email","pedro.evolucao@example.com","renda",24000,"telefone","11999999999")).statusCode());
  var f=emprestimo(u,"PRICE");String base="/api/financiamentos/"+f.numeroSolicitacao();
  var p=ler(request("GET",base+"/parcelas",u.token(),null),ParcelaResponse[].class);
  assertEquals(24,p.length);assertNotNull(p[0].amortizacao());assertTrue(p[0].valorAtualizado().compareTo(p[0].valorOriginal())<0);
  ler(request("POST","/api/parcelas/"+p[0].id()+"/pagamentos",u.token(),Map.of("valorPago",p[0].valorAtualizado())),ParcelaResponse.class);
  var ap=ler(request("POST",base+"/amortizacoes/simular",u.token(),Map.of("valor",1234.56,"modalidade","REDUZIR_PARCELA")),AmortizacaoResponse.class);
  assertEquals(23,ap.parcelasAntes());assertEquals(23,ap.parcelasDepois());assertTrue(ap.parcelaDepois().compareTo(ap.parcelaAntes())<0);assertTrue(ap.economiaJuros().signum()>0);
  assertEquals(404,request("POST",base+"/amortizacoes/simular",outra.token(),Map.of("valor",100,"modalidade","REDUZIR_PRAZO")).statusCode());
  assertEquals(401,request("POST",base+"/amortizacoes/simular",null,Map.of("valor",100,"modalidade","REDUZIR_PRAZO")).statusCode());
  ler(request("POST",base+"/amortizacoes",u.token(),confirmar(ap)),AmortizacaoResponse.class);
  assertEquals(400,request("POST",base+"/amortizacoes",u.token(),confirmar(ap)).statusCode());
  assertEquals(400,request("POST","/api/parcelas/"+p[1].id()+"/pagamentos",u.token(),Map.of("valorPago",p[1].valorAtualizado())).statusCode());
  var depois=ler(request("GET",base+"/parcelas",u.token(),null),ParcelaResponse[].class);assertEquals(24,depois.length);assertEquals(p[0].id(),depois[0].id());assertEquals("PAGA",depois[0].status().name());
  var hist=ler(request("GET",base+"/amortizacoes",u.token(),null),AmortizacaoHistorico[].class);assertEquals(1,hist.length);assertEquals(new BigDecimal("1234.56"),hist[0].valor());
  var pdf=request("GET",base+"/contrato/pdf",u.token(),null);assertEquals(200,pdf.statusCode());assertTrue(pdf.headers().firstValue("Content-Type").orElse("").contains("application/pdf"));
  try(var doc=Loader.loadPDF(pdf.body())){String texto=new PDFTextStripper().getText(doc);assertTrue(texto.contains("Camila Silva"));assertTrue(texto.contains("MINUTA DEMONSTRATIVA"));assertTrue(texto.contains("HISTORICO DE AMORTIZACOES"));assertTrue(texto.contains("CRONOGRAMA VIGENTE"));}
  assertEquals(404,request("GET",base+"/contrato/pdf",outra.token(),null).statusCode());
 }
 @Test void reducaoDePrazoQuitacaoTotalEPreservacaoDoContratoOriginal()throws Exception{
  var u=conta("Carlos Souza","12345678909","carlos.evolucao@example.com");var f=emprestimo(u,"PRICE");String base="/api/financiamentos/"+f.numeroSolicitacao();
  var original=ler(request("GET",base+"/contrato",u.token(),null),ContratoResponse.class);
  var ap=ler(request("POST",base+"/amortizacoes/simular",u.token(),Map.of("valor",3000,"modalidade","REDUZIR_PRAZO")),AmortizacaoResponse.class);
  assertTrue(ap.parcelasDepois()<ap.parcelasAntes());assertEquals(ap.saldoAntes().subtract(ap.valor()),ap.saldoDepois());
  ler(request("POST",base+"/amortizacoes",u.token(),confirmar(ap)),AmortizacaoResponse.class);
  var atual=ler(request("GET",base,u.token(),null),FinanciamentoResponse.class);
  assertTrue(atual.versao()>f.versao());
  var quitacao=ler(request("POST",base+"/amortizacoes/simular",u.token(),Map.of("valor",atual.saldoDevedor(),"modalidade","REDUZIR_PARCELA")),AmortizacaoResponse.class);
  assertEquals(0,quitacao.parcelasDepois());assertEquals(0,quitacao.saldoDepois().signum());assertTrue(quitacao.economiaJuros().signum()>0);
  ler(request("POST",base+"/amortizacoes",u.token(),confirmar(quitacao)),AmortizacaoResponse.class);
  atual=ler(request("GET",base,u.token(),null),FinanciamentoResponse.class);assertEquals("QUITADO",atual.status().name());assertEquals(0,atual.saldoDevedor().signum());
  assertEquals(original,ler(request("GET",base+"/contrato",u.token(),null),ContratoResponse.class));
 }
 @Test void sacAtrasaRegularizaERecalcula()throws Exception{
  var u=conta("Ana Costa","16899535009","ana.evolucao@example.com");var f=emprestimo(u,"SAC");String base="/api/financiamentos/"+f.numeroSolicitacao();
  var ps=ler(request("GET",base+"/parcelas",u.token(),null),ParcelaResponse[].class);assertTrue(ps[0].valorOriginal().compareTo(ps[1].valorOriginal())>0);
  var p=parcelas.findById(ps[0].id()).orElseThrow();p.setDataVencimento(CalculoFinanceiro.hoje().minusDays(3));parcelas.save(p);
  assertEquals(400,request("POST",base+"/amortizacoes/simular",u.token(),Map.of("valor",500,"modalidade","REDUZIR_PRAZO")).statusCode());
  var vencida=ler(request("GET","/api/parcelas/"+p.getId(),u.token(),null),ParcelaResponse.class);assertTrue(vencida.valorAtualizado().compareTo(vencida.valorOriginal())>0);
  ler(request("POST","/api/parcelas/"+p.getId()+"/pagamentos",u.token(),Map.of("valorPago",vencida.valorAtualizado())),ParcelaResponse.class);
  var ap=ler(request("POST",base+"/amortizacoes/simular",u.token(),Map.of("valor",2000,"modalidade","REDUZIR_PRAZO")),AmortizacaoResponse.class);
  assertTrue(ap.parcelasDepois()<ap.parcelasAntes());ler(request("POST",base+"/amortizacoes",u.token(),confirmar(ap)),AmortizacaoResponse.class);
 }
 @Test void pagamentoConcorrenteNaoDuplicaBaixa()throws Exception{
  var u=conta("Bruno Almeida","39053344705","bruno.evolucao@example.com");var f=emprestimo(u,"PRICE");String base="/api/financiamentos/"+f.numeroSolicitacao();
  var p=ler(request("GET",base+"/parcelas",u.token(),null),ParcelaResponse[].class)[0];
  java.util.function.Supplier<Integer> pagar=()->{try{return request("POST","/api/parcelas/"+p.id()+"/pagamentos",u.token(),Map.of("valorPago",p.valorAtualizado())).statusCode();}catch(Exception ex){throw new RuntimeException(ex);}};
  var a=CompletableFuture.supplyAsync(pagar);var b=CompletableFuture.supplyAsync(pagar);var status=new ArrayList<>(List.of(a.get(),b.get()));Collections.sort(status);assertEquals(List.of(200,400),status);
  assertEquals(1,ler(request("GET",base,u.token(),null),FinanciamentoResponse.class).parcelasPagas());
 }
}
