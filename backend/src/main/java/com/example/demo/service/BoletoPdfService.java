package com.example.demo.service;

import com.example.demo.entity.Parcela;
import com.example.demo.enums.StatusFinanciamento;
import com.example.demo.enums.StatusParcela;
import com.example.demo.exception.EntityNotFoundException;
import com.example.demo.exception.RegraNegocioException;
import com.example.demo.repository.ParcelaRepository;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Demonstrativo de uma parcela: nunca gera uma cobranca bancaria nem registra pagamento. */
@Service
public class BoletoPdfService {
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final ParcelaRepository parcelas;
    private final InadimplenciaService inadimplencia;

    public BoletoPdfService(ParcelaRepository parcelas, InadimplenciaService inadimplencia) {
        this.parcelas = parcelas;
        this.inadimplencia = inadimplencia;
    }

    @Transactional(readOnly = true)
    public byte[] gerar(Long id, String cpf) {
        Parcela parcela = parcelas.findById(id)
                .filter(p -> cpf.equals(p.getFinanciamento().getCliente().getCpf()))
                .orElseThrow(() -> new EntityNotFoundException("Parcela nao encontrada."));
        var financiamento = parcela.getFinanciamento();
        if (!parcela.isAtiva() || parcela.getStatus() == StatusParcela.PAGA
                || financiamento.getStatus() != StatusFinanciamento.APROVADO) {
            throw new RegraNegocioException("O boleto demonstrativo esta disponivel somente para parcelas ativas em aberto de um financiamento aprovado.");
        }
        var contrato = financiamento.getContrato();
        if (contrato == null) throw new RegraNegocioException("O financiamento ainda nao possui contrato.");

        LocalDate hoje = CalculoFinanceiro.hoje();
        long dias = inadimplencia.diasAtraso(parcela, hoje);
        BigDecimal multa = CalculoFinanceiro.moeda(inadimplencia.calcularMulta(parcela, dias));
        BigDecimal mora = CalculoFinanceiro.moeda(inadimplencia.calcularJurosMora(parcela, dias));
        BigDecimal valorAtual = CalculoFinanceiro.valorEmData(parcela, hoje);
        BigDecimal desconto = CalculoFinanceiro.moeda(parcela.getValorOriginal().subtract(valorAtual).max(BigDecimal.ZERO));

        try (PDDocument documento = new PDDocument();
             InputStream arquivoFonte = getClass().getResourceAsStream("/fonts/DejaVuSans.ttf")) {
            if (arquivoFonte == null) throw new IOException("Fonte do demonstrativo indisponivel.");
            var escrita = new Escrita(documento, PDType0Font.load(documento, arquivoFonte));
            escrita.titulo("BRADESCO | PROJETO ACADÊMICO", 12);
            escrita.titulo("BOLETO DEMONSTRATIVO", 20);
            escrita.titulo("SEM VALIDADE PARA PAGAMENTO", 13);
            escrita.texto("Documento fictício para apresentação do sistema. Não é uma cobrança bancária.");
            escrita.secao("IDENTIFICAÇÃO");
            escrita.texto("Titular: " + financiamento.getCliente().getNome());
            escrita.texto("CPF: " + formatarCpf(financiamento.getCliente().getCpf()));
            escrita.texto("Contrato: " + contrato.getNumeroContrato());
            escrita.texto("Solicitação: " + financiamento.getNumeroSolicitacao());
            escrita.texto("Parcela: " + parcela.getNumero() + " | Identificador da parcela: " + parcela.getId());
            escrita.texto("Vencimento original: " + DATA.format(parcela.getDataVencimento()));
            escrita.texto("Emissão e cálculo: " + DATA.format(hoje));
            escrita.texto("Dias de atraso na emissão: " + dias);
            escrita.secao("COMPOSIÇÃO DO VALOR NA DATA DA EMISSÃO");
            escrita.valor("Valor original da parcela", parcela.getValorOriginal(), false);
            escrita.valor("Multa única por atraso (2%)", multa, false);
            escrita.valor("Mora simples (0,033% por dia)", mora, false);
            escrita.valor("Desconto por antecipação", desconto, false);
            escrita.valor("Valor atualizado na emissão", valorAtual, true);
            escrita.texto("O valor acima usa as mesmas regras da tela de pagamento: valor original + multa + mora - desconto por antecipação.");
            escrita.secao("INFORMAÇÕES DO DEMONSTRATIVO");
            escrita.texto("Após o vencimento, a multa de 2% é aplicada uma única vez. A mora simples de 0,033% ao dia incide sobre o valor original da parcela, até a data do pagamento.");
            escrita.texto("Antes do vencimento, o desconto dos juros futuros é calculado pela taxa contratada. O valor efetivo é recalculado na data em que o pagamento for registrado no sistema.");
            escrita.texto("A emissão deste PDF não altera vencimentos, saldo, situação da parcela ou histórico. Não confirma pagamento nem quitação.");
            escrita.texto("Sem código de barras, linha digitável ou chave Pix. SEM VALIDADE PARA PAGAMENTO.");
            escrita.close();
            ByteArrayOutputStream resultado = new ByteArrayOutputStream();
            documento.save(resultado);
            return resultado.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Nao foi possivel gerar o boleto demonstrativo.", e);
        }
    }

    private static String formatarCpf(String cpf) {
        return cpf.replaceFirst("^(\\d{3})(\\d{3})(\\d{3})(\\d{2})$", "$1.$2.$3-$4");
    }

    private static String reais(BigDecimal valor) {
        return NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR")).format(valor);
    }

    private static final class Escrita implements AutoCloseable {
        private final PDDocument documento;
        private final PDType0Font fonte;
        private PDPageContentStream conteudo;
        private float y;

        Escrita(PDDocument documento, PDType0Font fonte) throws IOException {
            this.documento = documento;
            this.fonte = fonte;
            pagina();
        }

        private void pagina() throws IOException {
            if (conteudo != null) conteudo.close();
            PDPage pagina = new PDPage(PDRectangle.A4);
            documento.addPage(pagina);
            conteudo = new PDPageContentStream(documento, pagina);
            conteudo.setNonStrokingColor(144f / 255, 15f / 255, 21f / 255);
            conteudo.addRect(40, 809, 515, 4);
            conteudo.fill();
            y = 784;
        }

        void titulo(String texto, float tamanho) throws IOException {
            linha(texto, tamanho, true);
            y -= 5;
        }

        void secao(String texto) throws IOException {
            y -= 11;
            linha(texto, 11, true);
            y -= 3;
        }

        void valor(String rotulo, BigDecimal valor, boolean destaque) throws IOException {
            linha(rotulo + ": " + reais(valor), destaque ? 12 : 10, destaque);
            if (destaque) y -= 5;
        }

        void texto(String texto) throws IOException {
            String seguro = sanitizar(texto);
            StringBuilder atual = new StringBuilder();
            for (String palavra : seguro.split(" +")) {
                String candidato = atual.length() == 0 ? palavra : atual + " " + palavra;
                if (fonte.getStringWidth(candidato) / 1000 * 9 > 505 && atual.length() > 0) {
                    linha(atual.toString(), 9, false);
                    atual.setLength(0);
                }
                if (atual.length() > 0) atual.append(' ');
                atual.append(palavra);
            }
            if (atual.length() > 0) linha(atual.toString(), 9, false);
        }

        private String sanitizar(String texto) throws IOException {
            StringBuilder seguro = new StringBuilder();
            for (int codigo : texto.replaceAll("[\\r\\n\\t]+", " ").codePoints().toArray()) {
                String letra = new String(Character.toChars(codigo));
                try { fonte.encode(letra); seguro.append(letra); }
                catch (IllegalArgumentException e) { seguro.append('?'); }
            }
            return seguro.toString();
        }

        private void linha(String texto, float tamanho, boolean destaque) throws IOException {
            if (y < 55) pagina();
            conteudo.setNonStrokingColor(destaque ? 144f / 255 : .12f, destaque ? 15f / 255 : .12f,
                    destaque ? 21f / 255 : .12f);
            conteudo.beginText();
            conteudo.setFont(fonte, tamanho);
            conteudo.newLineAtOffset(45, y);
            conteudo.showText(sanitizar(texto));
            conteudo.endText();
            y -= tamanho + 5;
        }

        @Override
        public void close() throws IOException {
            if (conteudo != null) conteudo.close();
        }
    }
}
