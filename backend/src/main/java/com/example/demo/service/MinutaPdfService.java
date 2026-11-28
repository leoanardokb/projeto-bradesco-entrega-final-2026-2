package com.example.demo.service;

import java.io.*;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.demo.entity.*;
import com.example.demo.exception.EntityNotFoundException;
import com.example.demo.repository.*;

@Service
public class MinutaPdfService {
    private final FinanciamentoRepository financiamentos;
    private final com.example.demo.auth.UsuarioRepository usuarios;
    private final AmortizacaoRepository amortizacoes;
    public MinutaPdfService(FinanciamentoRepository f,com.example.demo.auth.UsuarioRepository u,AmortizacaoRepository a) {
        financiamentos=f;usuarios=u;amortizacoes=a;
    }
    @Transactional(readOnly=true)
    public byte[] gerar(UUID numero,String cpf) {
        Financiamento f=financiamentos.findByNumeroSolicitacaoAndCliente_Cpf(numero,cpf)
            .orElseThrow(() -> new EntityNotFoundException("Financiamento nao encontrado."));
        Contrato c=f.getContrato();
        if (c==null) throw new EntityNotFoundException("O contrato sera gerado apos aprovacao.");
        try (PDDocument doc=new PDDocument();InputStream fonte=getClass().getResourceAsStream("/fonts/DejaVuSans.ttf")) {
            Writer p=new Writer(doc,PDType0Font.load(doc,fonte));
            p.titulo("BRADESCO | PROJETO ACADEMICO");
            p.titulo("MINUTA DEMONSTRATIVA DE FINANCIAMENTO");
            p.texto("SEM VALIDADE JURIDICA OU EXECUTIVA. Documento ficticio para apresentacao do sistema.");
            p.texto("Contrato: "+c.getNumeroContrato()+" | Emissao: "+c.getDataEmissao());
            p.texto("Solicitacao: "+f.getNumeroSolicitacao());
            p.titulo("1. IDENTIFICACAO DAS PARTES");
            p.texto("Credor ficticio: Instituicao de demonstracao academica, sem vinculo com operacao bancaria real.");
            p.texto("Titular: "+f.getCliente().getNome());
            p.texto("CPF: "+f.getCliente().getCpf()+" | Nascimento: "+f.getCliente().getDataNascimento());
            usuarios.findByCpf(cpf).ifPresent(u -> {
                try { p.texto("E-mail: "+u.getEmail()+" | Telefone: "+(u.getTelefone()==null?"Nao informado":u.getTelefone())); }
                catch(IOException e){throw new UncheckedIOException(e);}
            });
            p.texto("Renda mensal informada: "+reais(f.getCliente().getRenda()));
            p.titulo("2. IDENTIFICACAO DO BEM");
            p.texto("Categoria: "+f.getBem().getCategoria()+" | Tipo: "+f.getBem().getTipo());
            p.texto("Descricao: "+Objects.toString(f.getBem().getDescricao(),"Nao informada"));
            var d=f.getBem().getDetalhes();
            if(d!=null) {
                if(d.marca()!=null) p.texto("Marca / modelo: "+d.marca()+" / "+Objects.toString(d.modelo(),""));
                if(d.ano()!=null) p.texto("Ano: "+d.ano()+" | Cor: "+Objects.toString(d.cor(),""));
                if(d.identificacao()!=null) p.texto("Placa / chassi / identificacao: "+d.identificacao());
                if(d.cidade()!=null) p.texto("Localizacao: "+Objects.toString(d.logradouro(),"")+", "+Objects.toString(d.numero(),"")+" - "+Objects.toString(d.bairro(),"")+" - "+d.cidade()+"/"+Objects.toString(d.estado(),"")+" CEP "+Objects.toString(d.cep(),""));
                if(d.condicao()!=null)p.texto("Condicao: "+d.condicao());
            }
            p.titulo("3. CONDICOES ORIGINAIS DA CONTRATACAO");
            p.texto("Valor do bem: "+reais(f.getValorBem())+" | Entrada: "+reais(f.getValorEntrada()));
            p.texto("Principal financiado: "+reais(c.getValorFinanciado())+" | Sistema: "+f.getSistemaAmortizacao());
            p.texto("Taxa mensal: "+c.getTaxaJurosMensal()+"% | Taxa efetiva anual: "+CalculoFinanceiro.anual(c.getTaxaJurosMensal())+"%");
            p.texto("Prazo original: "+c.getPrazoMeses()+" meses | Primeira parcela: "+reais(c.getValorParcela()));
            p.texto("Soma original das parcelas: "+reais(c.getValorTotalPago())+" | Total original com entrada: "+reais(c.getValorTotalPago().add(f.getValorEntrada())));
            p.texto("Juros contratuais e arredondamento em centavos. A ultima prestacao pode ser ajustada para zerar o saldo.");
            p.titulo("4. SITUACAO ATUAL EM "+CalculoFinanceiro.hoje());
            p.texto("Situacao: "+f.getStatus()+" | Saldo para quitacao hoje: "+reais(CalculoFinanceiro.saldoEmData(f,CalculoFinanceiro.hoje())));
            p.texto("A antecipacao usa o valor presente dos pagamentos futuros a taxa contratada, sem tarifa de antecipacao.");
            p.titulo("5. CRONOGRAMA VIGENTE");
            p.texto("N. | Vencimento | Prestacao | Juros | Amortizacao | Saldo projetado | Situacao");
            for(Parcela parcela:f.getParcelas().stream().filter(Parcela::isAtiva).sorted(Comparator.comparing(Parcela::getNumero)).toList()) {
                p.texto(parcela.getNumero()+" | "+parcela.getDataVencimento()+" | "+reais(parcela.getValorOriginal())+" | "+reais(parcela.getJuros())+" | "+reais(parcela.getAmortizacao())+" | "+reais(parcela.getSaldoFinal())+" | "+parcela.getStatus());
                if(parcela.getValorPago()!=null)p.texto("  Pago em "+parcela.getDataPagamento()+": "+reais(parcela.getValorPago())+". Desconto por antecipacao: "+reais(parcela.getDescontoAntecipacao()));
            }
            var historico=amortizacoes.findByFinanciamento_NumeroSolicitacaoOrderByIdDesc(numero);
            if(!historico.isEmpty()) {
                p.titulo("6. HISTORICO DE AMORTIZACOES");
                for(var a:historico) p.texto(a.getData()+" | "+a.getModalidade()+" | Pago: "+reais(a.getValor())+" | Saldo: "+reais(a.getSaldoAntes())+" -> "+reais(a.getSaldoDepois())+" | Economia projetada de juros: "+reais(a.getEconomiaJuros()));
            }
            p.titulo("NATUREZA DA DEMONSTRACAO");
            p.texto("Este documento nao constitui proposta de credito, contrato bancario real, boleto ou titulo executivo. Os dados sao os informados no sistema. As condicoes originais permanecem registradas; o cronograma vigente reflete pagamentos e amortizacoes posteriores.");
            p.texto("O calculo usa juros prefixados mensais e fracao de mes por calendario. Nao inclui IOF, tarifas, seguros ou indexadores e nao representa o CET de uma operacao real. As taxas sao informadas pelo usuario, sem consulta de ofertas do Bradesco ou de outros bancos.");
            p.finish();ByteArrayOutputStream output=new ByteArrayOutputStream();doc.save(output);return output.toByteArray();
        } catch(IOException e){throw new IllegalStateException("Nao foi possivel gerar a minuta.",e);}
    }
    private static String reais(BigDecimal v) { return v==null?"--":NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR")).format(v); }
    private static final class Writer {
        private final PDDocument doc;private final PDType0Font font;private PDPageContentStream stream;private float y;
        Writer(PDDocument d,PDType0Font f)throws IOException {doc=d;font=f;pagina();}
        void pagina()throws IOException {
            if(stream!=null)stream.close();PDPage page=new PDPage(PDRectangle.A4);doc.addPage(page);stream=new PDPageContentStream(doc,page);y=790;
            stream.setNonStrokingColor(144f/255,15f/255,21f/255);stream.addRect(40,810,515,4);stream.fill();
        }
        void titulo(String s)throws IOException {y-=10;linha(s,12,true);y-=3;}
        void texto(String s)throws IOException {
            StringBuilder seguro=new StringBuilder();
            for(int code:s.codePoints().toArray()) {
                String letra=new String(Character.toChars(code));
                try {font.encode(letra);seguro.append(letra);} catch(IllegalArgumentException ex) {seguro.append('?');}
            }
            s=seguro.toString();
            StringBuilder linha=new StringBuilder();
            for(String word:s.replaceAll("[\\r\\n]+"," ").split(" +")) {
                String candidato=linha.length()==0?word:linha+" "+word;
                if(font.getStringWidth(candidato)/1000*9>505 && linha.length()>0){linha(linha.toString(),9,false);linha.setLength(0);}
                if(linha.length()>0)linha.append(' ');linha.append(word);
            }
            if(linha.length()>0)linha(linha.toString(),9,false);
        }
        void linha(String s,float size,boolean titulo)throws IOException {
            if(y<55)pagina();
            stream.setNonStrokingColor(titulo?144f/255:.12f,titulo?15f/255:.12f,titulo?21f/255:.12f);
            stream.beginText();stream.setFont(font,size);stream.newLineAtOffset(45,y);stream.showText(s);stream.endText();y-=size+5;
        }
        void finish()throws IOException {if(stream!=null)stream.close();}
    }
}
