package com.example.demo.service;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import com.example.demo.enums.SistemaAmortizacao;
import com.example.demo.entity.*;
import com.example.demo.enums.StatusParcela;
import com.example.demo.exception.RegraNegocioException;
import static org.junit.jupiter.api.Assertions.*;
class CalculoFinanceiroTest {
 private BigDecimal d(String s){return new BigDecimal(s);}
 @Test void priceReferenciaCemMilUmPorCentoDozeMeses(){
  var p=CalculoFinanceiro.cronograma(d("100000.00"),12,d("1"),SistemaAmortizacao.PRICE);
  assertEquals(d("8884.88"),p.get(0).prestacao());assertEquals(d("1000.00"),p.get(0).juros());
  assertEquals(d("7884.88"),p.get(0).amortizacao());assertEquals(d("92115.12"),p.get(0).saldoFinal());
  assertEquals(d("8884.85"),p.get(11).prestacao());
  assertEquals(d("106618.53"),p.stream().map(v->v.prestacao()).reduce(BigDecimal.ZERO,BigDecimal::add));
 }
 @Test void sacReferenciaAmortizacaoConstanteEPrestacoesDecrescentes(){
  var p=CalculoFinanceiro.cronograma(d("12000"),12,d("1.5"),SistemaAmortizacao.SAC);
  assertEquals(d("1180.00"),p.get(0).prestacao());assertEquals(d("1015.00"),p.get(11).prestacao());
  assertEquals(d("1170.00"),p.stream().map(v->v.juros()).reduce(BigDecimal.ZERO,BigDecimal::add));
  for(var v:p)assertEquals(d("1000.00"),v.amortizacao());
 }
 @Test void zeroJurosTrataCentavosNaUltimaParcela(){
  var p=CalculoFinanceiro.cronograma(d("1000"),3,d("0"),SistemaAmortizacao.PRICE);
  assertEquals(d("333.33"),p.get(0).prestacao());assertEquals(d("333.34"),p.get(2).prestacao());
  assertEquals(d("0.00"),p.get(2).saldoFinal());assertEquals(d("0.00"),p.get(1).juros());
 }
 @Test void planosConservamPrincipalEFechamEmZero(){
  for(var sistema:SistemaAmortizacao.values())for(String[] caso:new String[][]{{"15000","24","1.5"},{"999999.99","420","0.01"},{"120000","360","0.8"},{"5000.01","36","0"},{"100000","420","20"}}){
   BigDecimal principal=d(caso[0]);var p=CalculoFinanceiro.cronograma(principal,Integer.parseInt(caso[1]),d(caso[2]),sistema);
   BigDecimal anterior=CalculoFinanceiro.moeda(principal),amort=BigDecimal.ZERO,total=BigDecimal.ZERO,juros=BigDecimal.ZERO;
   for(var v:p){assertEquals(anterior,v.saldoInicial());assertTrue(v.amortizacao().signum()>=0);assertEquals(v.prestacao(),v.juros().add(v.amortizacao()));anterior=v.saldoFinal();amort=amort.add(v.amortizacao());juros=juros.add(v.juros());total=total.add(v.prestacao());}
   assertEquals(d("0.00"),anterior);assertEquals(CalculoFinanceiro.moeda(principal),amort);assertEquals(total,amort.add(juros));
  }
 }
 @Test void intervaloMaiorAposParcelasAntecipadasMantemEquivalenciaFinanceira(){
  var p=CalculoFinanceiro.cronograma(d("12000"),21,d("1.5"),SistemaAmortizacao.PRICE,null,null,4);
  BigDecimal pv=BigDecimal.ZERO;
  for(var v:p)pv=pv.add(v.prestacao().divide(CalculoFinanceiro.fator(d("1.5"),v.numero()+3),CalculoFinanceiro.MC));
  assertTrue(pv.subtract(d("12000")).abs().compareTo(d("0.10"))<0);
  assertEquals(d("0.00"),p.get(p.size()-1).saldoFinal());
 }
 @Test void taxaAnualEfetivaNaoEhMensalVezesDoze(){assertEquals(d("19.5618"),CalculoFinanceiro.anual(d("1.5")));}
 @Test void descontoAntecipadoUsaTaxaContratadaECalendario(){
  var f=new Financiamento();f.setTaxaJurosMensal(d("1"));var p=new Parcela();p.setFinanciamento(f);p.setStatus(StatusParcela.PENDENTE);p.setValorOriginal(d("101.00"));p.setDataVencimento(LocalDate.of(2027,2,28));
  assertEquals(1.0,CalculoFinanceiro.mesesAte(LocalDate.of(2027,1,31),p.getDataVencimento()));
  assertEquals(d("100.00"),CalculoFinanceiro.valorEmData(p,LocalDate.of(2027,1,31)));
  assertEquals(d("101.00"),CalculoFinanceiro.valorEmData(p,p.getDataVencimento()));
 }
 @Test void atrasoAplicaMultaDoisPorCentoEMoraDiaria(){
  var f=new Financiamento();f.setTaxaJurosMensal(d("1"));var p=new Parcela();p.setFinanciamento(f);p.setStatus(StatusParcela.PENDENTE);p.setValorOriginal(d("100"));p.setDataVencimento(LocalDate.of(2027,1,1));
  assertEquals(d("102.30"),CalculoFinanceiro.valorEmData(p,LocalDate.of(2027,1,10)));
 }
 @Test void rejeitaPrazoQueProduziriaAmortizacaoInferiorAUmCentavo(){assertThrows(RegraNegocioException.class,()->CalculoFinanceiro.cronograma(d("1"),420,d("0"),SistemaAmortizacao.SAC));}
}
