#!/usr/bin/env python3
"""Gera o pitch acadêmico Bradesco (10 slides / 10 minutos).

Dependências: python-pptx e PyMuPDF (fitz).
Uso: python docs/apresentacao/gerar_apresentacao.py
     python docs/apresentacao/gerar_apresentacao.py --deployment-status 'Estado confirmado pela equipe'
Fontes de conteúdo: ../ENTREGA_FINAL.md e ../ROTEIRO_PITCH.md.
"""
from __future__ import annotations

import argparse
from pathlib import Path
import re

import fitz
from lxml import etree
from pptx.opc.constants import RELATIONSHIP_TYPE as RT
from pptx import Presentation
from pptx.dml.color import RGBColor
from pptx.enum.shapes import MSO_SHAPE
from pptx.enum.text import MSO_ANCHOR, PP_ALIGN
from pptx.util import Inches, Pt

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
ASSETS = HERE / 'assets'
ASSETS.mkdir(exist_ok=True)
BG = '#0C0D11'
CARD = '#17171D'
CARD2 = '#24232B'
RED = '#CC092F'
DARKRED = '#531324'
PINK = '#FF92A8'
TEXT = '#F5F5F6'
GRAY = '#BCBEC0'
LINE = '#39373E'
GREEN = '#74D6A2'
FONT = 'Arial'
W, H = 13.333333, 7.5
P = Presentation()
P.slide_width, P.slide_height = Inches(W), Inches(H)
P.core_properties.title = 'Bradesco — Simulação e acompanhamento de financiamentos'
P.core_properties.subject = 'Pitch acadêmico de 10 minutos; solução, demonstração, IA no desenvolvimento e limites.'
P.core_properties.author = 'Leonardo Bruno Silva Lima; Wlademir Rodrigues de Lima Filho; Breno Jose Alcantara de Santana; Juan Lucas Cariolano Nascimento; Valesca Ramos dos Santos'
P.core_properties.keywords = 'Bradesco, financiamento, MVP acadêmico, pitch, Price, SAC, privacidade'
P.core_properties.comments = 'Criado a partir de ENTREGA_FINAL.md e ROTEIRO_PITCH.md. Não representa oferta bancária.'


def rgb(value: str):
    return RGBColor.from_string(value.lstrip('#'))


def rect(slide, x, y, w, h, fill=CARD, border=None, radius=True):
    shape = slide.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE if radius else MSO_SHAPE.RECTANGLE,
                                   Inches(x), Inches(y), Inches(w), Inches(h))
    shape.fill.solid(); shape.fill.fore_color.rgb = rgb(fill)
    if border:
        shape.line.color.rgb = rgb(border); shape.line.width = Pt(1)
    else:
        shape.line.fill.background()
    if radius:
        shape.adjustments[0] = 0.12
    return shape


def text(slide, value, x, y, w, h, size=20, color=TEXT, bold=False, align=PP_ALIGN.LEFT, margin=0,
         valign=MSO_ANCHOR.TOP, name=None):
    shape = slide.shapes.add_textbox(Inches(x), Inches(y), Inches(w), Inches(h))
    if name: shape.name = name
    tf = shape.text_frame; tf.clear(); tf.word_wrap = True
    tf.margin_left = tf.margin_right = Inches(margin)
    tf.margin_top = tf.margin_bottom = Inches(margin)
    tf.vertical_anchor = valign
    for index, line in enumerate(str(value).split('\n')):
        p = tf.paragraphs[0] if index == 0 else tf.add_paragraph()
        p.text = line; p.alignment = align
        p.font.name = FONT; p.font.size = Pt(size); p.font.bold = bold; p.font.color.rgb = rgb(color)
        p.space_before = Pt(0); p.space_after = Pt(5)
        p.line_spacing = 1.12
    return shape


def line(slide, x, y, w, color=LINE, thickness=1):
    return rect(slide, x, y, w, thickness/72, color, radius=False)


def pill(slide, label, x, y, w, color=PINK, fill=DARKRED, size=13):
    rect(slide, x, y, w, .38, fill)
    return text(slide, label, x+.13, y+.06, w-.26, .25, size, color, True)


def icon_png(name, paths):
    path = ASSETS / (name + '.png')
    svg = f'<svg xmlns="http://www.w3.org/2000/svg" width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="{PINK}" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round">{paths}</svg>'
    doc = fitz.open(stream=svg.encode(), filetype='svg')
    doc[0].get_pixmap(matrix=fitz.Matrix(4, 4), alpha=True).save(path)
    return path


ICONS = {
    'screen': '<rect x="3" y="4" width="18" height="13" rx="2"/><path d="M8 21h8M12 17v4"/>',
    'api': '<path d="m8 5-6 7 6 7m8-14 6 7-6 7m-3-16-2 18"/>',
    'db': '<ellipse cx="12" cy="5" rx="8" ry="3"/><path d="M4 5v14c0 4 16 4 16 0V5M4 12c0 4 16 4 16 0"/>',
    'lock': '<rect x="5" y="10" width="14" height="11" rx="2"/><path d="M8 10V7a4 4 0 0 1 8 0v3M12 14v3"/>',
    'doc': '<path d="M14 2H5v20h14V7l-5-5Zm0 0v5h5M8 11h8M8 15h8M8 18h5"/>',
    'check': '<circle cx="12" cy="12" r="9"/><path d="m7 12 3 3 7-7"/>',
    'clock': '<circle cx="12" cy="12" r="9"/><path d="M12 6v6l4 2"/>',
    'user': '<circle cx="12" cy="7" r="4"/><path d="M4 22v-3a8 8 0 0 1 16 0v3"/>',
    'arrow': '<path d="M3 12h18m-6-6 6 6-6 6"/>',
}
for key, paths in ICONS.items(): icon_png(key, paths)
logo_path = ASSETS / 'bradesco-logo-branco.png'
logo_svg = ROOT / 'frontend/public/bradesco-logo-branco.svg'
logo_doc = fitz.open(stream=logo_svg.read_bytes(), filetype='svg')
logo_doc[0].get_pixmap(matrix=fitz.Matrix(4, 4), alpha=True).save(logo_path)


def icon(slide, name, x, y, size=.40):
    slide.shapes.add_picture(str(ASSETS/(name+'.png')), Inches(x), Inches(y), width=Inches(size), height=Inches(size))


def notes(slide, timing, narration, action=None):
    message = f'TEMPO: {timing}\n\nFALA SUGERIDA\n{narration}'
    if action: message += '\n\nAÇÃO / DEMONSTRAÇÃO\n' + action
    slide.notes_slide.notes_text_frame.text = message


def new_slide(section, title, subtitle=None):
    slide = P.slides.add_slide(P.slide_layouts[6])
    slide.background.fill.solid(); slide.background.fill.fore_color.rgb = rgb(BG)
    rect(slide, 0, 0, W, .055, RED, radius=False)
    slide.shapes.add_picture(str(logo_path), Inches(.70), Inches(.30), width=Inches(1.82))
    text(slide, section.upper(), 8.0, .38, 4.63, .26, 11, GRAY, True, PP_ALIGN.RIGHT)
    text(slide, title, .70, 1.02, 11.93, 1.04, 34, TEXT, True)
    if subtitle: text(slide, subtitle, .73, 1.91, 11.8, .55, 17, GRAY)
    line(slide, .70, 6.97, 11.93)
    text(slide, 'MVP acadêmico · identidade visual de referência · sem vínculo bancário', .72, 7.10, 10.5, .20, 9, GRAY)
    text(slide, f'{len(P.slides):02d} / 10', 11.55, 7.08, 1.05, .24, 11, GRAY, align=PP_ALIGN.RIGHT)
    return slide


def card_label(slide, heading, detail, x, y, w, h, pict=None, color=PINK):
    rect(slide, x, y, w, h, CARD, LINE)
    tx = x+.24
    if pict:
        icon(slide, pict, tx, y+.24); tx += .55
    text(slide, heading, tx, y+.24, w-(tx-x)-.23, .56, 20, color, True)
    text(slide, detail, x+.24, y+.98, w-.48, h-1.08, 18, TEXT)


def read_links():
    source = (HERE.parent/'ENTREGA_FINAL.md').read_text(encoding='utf-8')
    links = {}
    for label in ['Repositório GitHub', 'Interface publicada', 'API pública']:
        match = re.search(r'\*\*'+re.escape(label)+r':\*\*\s*(.+)', source)
        found = re.search(r'https://[^\s)\]]+', match.group(1)) if match else None
        if found: links[label] = found.group(0)
    return links


def add_link(slide, label, address, x, y, w):
    obj = text(slide, label, x, y, w, .35, 14, PINK, True)
    if address:
        run = obj.text_frame.paragraphs[0].runs[0]
        run.hyperlink.address = address
        run.font.color.rgb = rgb(PINK)
        run.font.underline = True
    return obj


def build(deployment_status):
    links = read_links()
    # 1: problema, proposta e natureza do uso de IA.
    s = new_slide('Problema e proposta', 'Entender o financiamento.\nAcompanhar as próprias decisões.')
    card_label(s, 'O problema', 'Comparar parcelas, juros e saldo.\nEntender atraso e antecipação.\nAcompanhar somente seus dados.', .72, 2.65, 5.40, 2.72, 'user')
    card_label(s, 'Nossa proposta', 'Um portal individual com simulação,\nacompanhamento e confirmação\nantes das operações.', 6.35, 2.65, 6.25, 2.72, 'check')
    rect(s, .72, 5.74, 11.88, .65, DARKRED)
    text(s, 'ChatGPT/Codex na engenharia. O produto atual não chama IA em execução.', .98, 5.91, 11.35, .32, 17, TEXT, True)
    notes(s, '00:00–00:45 · 45 s', 'Apresentamos um MVP acadêmico de simulação e acompanhamento de financiamentos. O foco é clareza: entender o que se paga, o que fica de saldo e o efeito de cada decisão. A primeira versão também compartilhava bens entre contas, o que contrariava o uso individual. A evolução aproximou a experiência desse objetivo. Desde o início, distinguimos uso de IA na engenharia de IA no aplicativo: ChatGPT/Codex apoiaram o desenvolvimento; não há inferência no produto atual.')

    # 2: arquitetura e publicação.
    s = new_slide('Como funciona', 'Uma interface, uma API e um banco.', 'O cálculo financeiro e a autorização são executados pela API Java.')
    card_label(s, 'Interface', 'Next.js · React\nTypeScript · Tailwind', .72, 2.75, 3.62, 2.12, 'screen')
    icon(s, 'arrow', 4.46, 3.49, .40)
    card_label(s, 'API', 'Spring Boot · Java\nRegras e PDFs via PDFBox', 4.95, 2.75, 3.63, 2.12, 'api')
    icon(s, 'arrow', 8.70, 3.49, .40)
    card_label(s, 'Persistência', 'JPA / Hibernate\nH2 em arquivo na demo', 9.19, 2.75, 3.41, 2.12, 'db')
    text(s, deployment_status, .78, 5.30, 11.5, .55, 19, PINK, True)
    text(s, 'Frontend publicado exige API acessível e persistência para completar o fluxo.', .78, 5.96, 11.5, .42, 16, GRAY)
    if links:
        for index, (label, address) in enumerate(links.items()): add_link(s, label, address, .80+index*4, 6.50, 3.8)
    else:
        text(s, 'Links reais do repositório, interface e API: a confirmar pela equipe.', .78, 6.47, 11.5, .30, 14, GRAY)
    notes(s, '00:45–01:25 · 40 s', 'O navegador usa uma interface Next.js/React que chama a API Spring Boot. No servidor ficam matemática, autorização, persistência e PDFs. O H2 em arquivo atende à demonstração local. Publicar só o frontend não publica automaticamente o Java nem cria um banco persistente. Devemos informar o estado efetivamente verificado da implantação e mostrar apenas links reais.', 'Exibir os links confirmados. Se a API pública estiver indisponível, declarar o limite e demonstrar o ambiente local preparado.\n'+ '\n'.join(f'{k}: {v}' for k,v in links.items()))

    # 3: entrada da demonstração.
    s = new_slide('Demonstração', 'Um único exemplo. Um fluxo que pode recomeçar.', 'Dados fictícios, privados da conta demonstrativa.')
    rect(s, .72, 2.70, 5.06, 3.63, CARD, LINE)
    pill(s, 'HONDA FIT · EXEMPLO AUTOMÁTICO', .99, 2.98, 4.51, size=12)
    text(s, 'R$ 35 mil', 1.01, 3.65, 4.4, .63, 38, TEXT, True)
    text(s, 'Bem de R$ 35.000,00\nEntrada de R$ 10.000,00\nPrincipal de R$ 25.000,00', 1.02, 4.43, 4.35, 1.17, 19)
    text(s, 'Price · 12 meses · 1,50% a.m.', 1.02, 5.76, 4.4, .35, 18, PINK, True)
    card_label(s, 'Contrato aprovado', 'Uma parcela vencida há 10 dias.\nAs outras 11 estão a vencer.', 6.08, 2.70, 6.52, 1.98, 'clock')
    rect(s, 6.08, 4.93, 6.52, 1.40, CARD2)
    text(s, 'F5 mantém a sessão.\nNovo login restaura só o exemplo automático.', 6.36, 5.21, 5.95, .85, 19, TEXT, True)
    notes(s, '01:25–02:15 · 50 s', 'Entramos na conta demonstrativa e mostramos somente o Honda Fit. O bem custa 35 mil reais; com entrada de 10 mil, o principal é 25 mil, em 12 meses a 1,50% ao mês na Price. O contrato segue aprovado enquanto há saldo; o atraso aparece na parcela e no indicador de pagamento. F5 mantém as alterações desta sessão. Um novo login válido restaura apenas o exemplo automático, para permitir repetir o pitch. Contas pessoais e financiamentos personalizados mantêm seus dados.', 'Acessar demonstracao@projeto.local / DemoBradesco2026. Usar uma única sessão demo ativa; um novo login revoga as anteriores. Deixar o financiamento e a parcela atrasada visíveis.')

    # 4: encargo e documento seguro.
    s = new_slide('Atraso e confirmação', 'O custo do atraso aparece antes de confirmar.', 'Exemplo didático: parcela de R$ 1.000,00 paga 10 dias depois do vencimento.')
    metrics = [('Original', 'R$ 1.000,00'), ('Multa única · 2%', 'R$ 20,00'), ('Mora · 10 dias', 'R$ 3,30'), ('Total no exemplo', 'R$ 1.023,30')]
    for i,(label,value) in enumerate(metrics):
        x=.72+i*3.015
        rect(s,x,2.73,2.82,1.47,DARKRED if i==3 else CARD,LINE if i!=3 else None)
        text(s,label,x+.20,2.94,2.43,.45,15,GRAY if i<3 else PINK,True)
        text(s,value,x+.20,3.51,2.45,.49,24,TEXT,True)
    text(s,'Mora simples: 0,033% ao dia sobre o valor original. No vencimento, zero encargos.',.80,4.43,11.6,.53,17,GRAY)
    rect(s,.72,5.24,11.88,1.11,CARD2)
    icon(s,'doc',.98,5.55,.43)
    text(s,'Boleto demonstrativo',1.62,5.45,4.45,.35,21,TEXT,True)
    text(s,'Abrir ou baixar o PDF não registra pagamento.',1.62,5.92,5.61,.32,15,GRAY)
    pill(s,'SEM VALIDADE PARA PAGAMENTO',7.48,5.62,4.79,size=13)
    notes(s,'02:15–03:55 · 100 s','Vamos abrir Pagar e conferir a prévia do boleto: vencimento, prestação original, multa, mora e valor atualizado. O documento informa SEM VALIDADE PARA PAGAMENTO; não contém linha digitável, código de barras ou Pix válidos. Fechamos a prévia sem confirmar para mostrar que abrir o PDF não paga. Na aba Simular atraso, comparamos zero e dez dias e voltamos: a consulta hipotética não altera o estado. O exemplo numérico do slide usa uma parcela de mil reais, para facilitar a conta; não é o valor da parcela do Honda Fit. A multa é única, de 2%, e a mora é simples, de 0,033% ao dia sobre o valor original.','No aplicativo: abrir boleto, apontar componentes, fechar sem pagar, simular atraso de 0 e 10 dias e retornar à lista. Mostrar que a parcela permanece em aberto.')

    # 5: escolhas de cálculo + pagamento extra.
    s = new_slide('Simulação e antecipação', 'Escolhas diferentes. Efeitos visíveis no saldo.')
    for x,head,sub,is_sac in [(.72,'Price','Prestação base fixa',False),(6.80,'SAC','Amortização-base constante',True)]:
        rect(s,x,2.35,5.80,1.91,CARD,LINE)
        text(s,head,x+.25,2.56,2.5,.42,24,PINK,True)
        text(s,sub,x+.25,3.12,3.04,.70,17,TEXT)
        for i in range(5):
            bh=.72-i*.105 if is_sac else .64
            rect(s,x+3.38+i*.41,3.73-bh,.25,bh,PINK if is_sac else RED,radius=False)
    text(s,'Comparação qualitativa; a taxa, o principal e o prazo precisam ser os mesmos.',.80,4.43,11.6,.35,14,GRAY)
    text(s,'Ao antecipar, o usuário escolhe:',.78,4.98,11.5,.45,22,TEXT,True)
    for x,title,detail in [(.72,'Reduzir prazo','Terminar mais cedo'),(4.75,'Reduzir prestação','Pagar menos por mês'),(8.78,'Quitar','Zerar o saldo hoje')]:
        rect(s,x,5.55,3.82,.93,DARKRED)
        text(s,title,x+.20,5.70,3.42,.32,19,TEXT,True)
        text(s,detail,x+.20,6.10,3.42,.28,14,PINK)
    notes(s,'03:55–05:45 · 110 s','Na Price, a prestação base se mantém e a amortização cresce ao longo do tempo; no SAC, a amortização-base é constante e as parcelas diminuem. A comparação do slide é qualitativa. Os valores reais vêm do cronograma da API. Confirmamos agora o pagamento simulado da parcela vencida, pois é preciso regularizar vencidos antes de antecipar. Depois mostramos uma prévia de antecipação: reduzir prazo ou reduzir prestação. O saldo de quitação desconta juros futuros, por isso difere da soma nominal das parcelas. A prévia mostra os efeitos antes de confirmar, preservando contrato e pagamentos pessoais anteriores. Ao final, saímos e entramos na demo: o atraso reaparece apenas no exemplo automático.','Confirmar o pagamento da vencida. Simular antecipação e comparar as opções; confirmar só se houver tempo. Mostrar cronograma. Sair e entrar novamente na demo para repetir o exemplo. Não entrar em outra aba simultaneamente.')

    # 6: isolamento demonstrável.
    s = new_slide('Privacidade', 'A propriedade do bem é conferida na API.', 'Cada conta recebe somente os seus bens e dados financeiros.')
    card_label(s,'Conta A','Bens e financiamentos\ndo titular A',.72,2.77,3.32,2.34,'user')
    card_label(s,'API verifica o titular','Listar · consultar · editar\nSimular · solicitar · abrir PDFs',4.34,2.77,4.65,2.34,'lock')
    card_label(s,'Conta B','Bens e financiamentos\ndo titular B',9.29,2.77,3.31,2.34,'user')
    for x,label,w in [(.80,'Sessão autenticada',3.43),(4.55,'Estado limpo na troca de conta',4.33),(9.20,'Migração conservadora',3.32)]: pill(s,label,x,5.48,w,size=12)
    text(s,'Ocultar o CPF ajuda na tela. O controle de acesso protege os dados.',.80,6.19,11.5,.43,19,TEXT,True)
    notes(s,'05:45–06:35 · 50 s','O principal aprendizado de privacidade foi que esconder um card não resolve compartilhamento. O proprietário precisa ser atribuído a partir da sessão e conferido em todas as operações da API. A interface também limpa o estado e ignora respostas da conta anterior. Na migração, um histórico com um único titular identificável permite atribuição; bens ambíguos são preservados e ocultados, sem entregar tudo ao primeiro login. CPF oculto é uma proteção visual, enquanto a autorização efetiva fica no servidor.','Se possível, mostrar evidência do teste com duas contas e respostas de acesso negado. Não usar dados pessoais reais.')

    # 7: IA efetiva e limite rubrica.
    s = new_slide('Engenharia de prompt', 'IA ajudou a construir. Verificação decidiu o que entrou.')
    phases=[('Pedido',.78),('Implementação',3.93),('Teste e revisão',7.08)]
    for label,x in phases:
        rect(s,x,2.37,2.95,.65,CARD2);text(s,label,x+.15,2.55,2.65,.29,17,TEXT,True,PP_ALIGN.CENTER)
    icon(s,'arrow',3.70,2.49,.31);icon(s,'arrow',6.85,2.49,.31)
    card_label(s,'Falha 1: escopo','Um exemplo foi pedido; três foram criados.\nCorreção: um Honda Fit e migração restrita.',.72,3.44,5.80,1.88)
    card_label(s,'Falha 2: execução','Comandos presumiam uma pasta diferente.\nCorreção: conferir estrutura, diretório e porta.',6.80,3.44,5.80,1.88)
    rect(s,.72,5.70,11.88,.71,DARKRED)
    text(s,'Sem inferência de IA no aplicativo: o requisito “AI-Powered” permanece parcial.',.98,5.89,11.3,.34,18,TEXT,True)
    notes(s,'06:35–07:40 · 65 s','ChatGPT/Codex apoiaram a decomposição dos pedidos, a implementação, o diagnóstico, os testes e a documentação. Isso trouxe propostas que precisaram ser confrontadas com critérios observáveis. Mostramos dois erros: três exemplos em vez de um, e comandos incompatíveis com a pasta extraída. A reformulação explicitou quantidade, limites e ambiente; depois foram executados testes. O registro de prompts foi reconstruído nesta entrega e será versionado a partir dela: não comprova commits históricos. Não há prompt de inferência no produto e não apresentamos aprovação determinística como IA. A integração de IA ao MVP permanece uma lacuna declarada.','Abrir o registro de prompts e o documento dos dois casos, se houver tempo. Citar P10 e P03 sem inventar datas ou commits.')

    # 8: evidências e limites.
    s = new_slide('Qualidade e limites', 'O que está comprovado — e o que ainda falta.')
    rect(s,.72,2.51,3.44,3.56,CARD,LINE)
    text(s,'44',.99,2.95,2.88,1.40,98,PINK,True)
    text(s,'testes automatizados\nna versão de referência',1.03,4.57,2.85,1.12,19,TEXT,True)
    cases=[('Autenticação e titularidade','check'),('Cálculo, centavos e antecipação','check'),('Pagamentos e concorrência','check'),('PDFs, migração e reset da demo','check')]
    for i,(label,pict) in enumerate(cases):
        yy=2.62+i*.75;icon(s,pict,4.64,yy,.36);text(s,label,5.18,yy+.01,7.07,.43,20,TEXT)
    text(s,'Implantação: validar navegador → API → persistência.',4.66,5.91,7.52,.50,17,PINK,True)
    text(s,'Limites: sem integração bancária, CET completo ou verificação externa de identidade.',.80,6.46,11.6,.33,15,GRAY)
    notes(s,'07:40–08:30 · 50 s','A última versão de referência validada registra 44 testes automatizados. A cobertura inclui autenticação, isolamento, matemática, arredondamento, pagamentos concorrentes, antecipação, PDFs e o ciclo da demonstração. Testes aprovados não substituem a verificação do ambiente publicado: precisamos seguir o caminho navegador, API e persistência. Não há integração bancária, CET completo, verificação de identidade ou cobrança real. Se a IA gerar código incorreto, revisamos e testamos; o aplicativo não depende de um modelo em execução para funcionar.','Conferir antes do pitch o resultado dos testes da versão apresentada. Se a configuração de implantação mudou, apresentar o estado atual confirmado, sem transferir automaticamente a evidência de 44 testes ao deploy.')

    # 9: custo sem números inventados.
    s = new_slide('Custos e viabilidade', 'Zero chamadas de modelo. Custo total ainda precisa ser medido.')
    rect(s,.72,2.57,4.14,3.61,DARKRED)
    text(s,'0',1.03,2.98,3.49,1.38,92,TEXT,True)
    text(s,'chamadas de IA\nno uso do produto',1.06,4.47,3.43,.88,21,TEXT,True)
    text(s,'API de IA por operação: R$ 0',1.06,5.64,3.45,.35,15,PINK,True)
    costs=['Assinatura e trabalho de desenvolvimento','Hospedagem do frontend','API, banco e armazenamento','Operação, suporte e manutenção']
    for i,label in enumerate(costs):
        yy=2.62+i*.84;rect(s,5.21,yy,7.39,.69,CARD,LINE)
        text(s,label,5.41,yy+.16,4.92,.40,17,TEXT)
        text(s,'Não informado',10.38,yy+.19,1.99,.35,13,GRAY,True,PP_ALIGN.RIGHT)
    text(s,'Uma futura IA acrescenta custo de modelo, tokens, volume e operação.',.80,6.49,11.5,.33,15,GRAY)
    notes(s,'08:30–09:15 · 45 s','O produto não faz chamadas a modelos e, portanto, seu custo incremental de API de IA por operação é zero. Isso não significa custo total zero. A equipe ainda não informou os valores de assinatura de desenvolvimento, infraestrutura ou manutenção, então não atribuímos preços. A API Java e o banco precisam de hospedagem e persistência adequadas. Para uma IA futura, o orçamento dependerá do modelo, preços, volume e tokens, além da operação. Não foi realizado benchmark de escala nem demonstrada economia financeira.','Usar apenas custos reais confirmados, se forem fornecidos pela equipe. Não apresentar plano de hospedagem gratuito como garantia permanente.')

    # 10: próximos passos e composição a confirmar.
    s = new_slide('Próximos passos e equipe', 'Evoluir a experiência sem perder controle dos números.')
    items=[('01','Explicador por IA','Dados calculados pela API, limites e fallback.'),
           ('02','Infraestrutura persistente','Banco de produção, backup e observabilidade.'),
           ('03','Avaliação e qualidade','Fidelidade, privacidade, clareza, custo e latência.')]
    for i,(n,heading,detail) in enumerate(items):
        yy=2.42+i*1.28;rect(s,.72,yy,5.42,1.12,CARD,LINE)
        pill(s,n,.93,yy+.20,.55,size=12)
        text(s,heading,1.72,yy+.16,4.15,.34,18,PINK,True)
        text(s,detail,1.01,yy+.65,4.85,.44,15,TEXT)
    rect(s,6.43,2.42,6.17,3.98,CARD2)
    text(s,'Equipe e responsabilidades',6.69,2.66,5.64,.42,21,TEXT,True)
    equipe=[('Leonardo Bruno Silva Lima','Backend e design'),
            ('Wlademir Rodrigues de Lima Filho','Backend'),
            ('Breno Jose Alcantara de Santana','Documentação'),
            ('Juan Lucas Cariolano Nascimento','Frontend'),
            ('Valesca Ramos dos Santos','Documentação')]
    for i,(nome,papel) in enumerate(equipe):
        yy=3.27+i*.57
        text(s,nome,6.72,yy,5.55,.32,16,TEXT,True)
        text(s,papel,6.72,yy+.31,5.55,.24,12,PINK)
    text(s,'Turma / squad: não informado.',6.72,6.56,5.55,.26,12,GRAY)
    notes(s,'09:15–10:00 · 45 s','O caminho de evolução inclui um explicador por IA que use valores já calculados pela API e não invente taxas ou decisões de crédito. Antes de publicar, precisamos avaliar fidelidade, privacidade, clareza, custo e latência. Também estão previstos banco de produção, backup e observabilidade. A equipe confirmou as responsabilidades: Leonardo Bruno Silva Lima atuou em backend e design; Wlademir Rodrigues de Lima Filho, em backend; Breno Jose Alcantara de Santana e Valesca Ramos dos Santos, na documentação; Juan Lucas Cariolano Nascimento, no frontend. Turma e squad não foram informados. A contribuição demonstrada é tornar as decisões financeiras mais compreensíveis e o acesso aos dados mais controlado.','Apresentar os integrantes e as frentes confirmadas. Distribuir a fala nominalmente antes do pitch. Não inferir turma ou squad.')

    return P


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--deployment-status', default='Implantação pública: estado final a confirmar pela equipe.')
    parser.add_argument('--output', type=Path, default=HERE/'Pitch_Bradesco_10_minutos.pptx')
    args = parser.parse_args()
    presentation = build(args.deployment_status)
    # O tema também define a cor dos hyperlinks, inclusive na exportação por LibreOffice.
    theme_part = next(rel.target_part for rel in presentation.slide_master.part.rels.values() if rel.reltype == RT.THEME)
    theme_xml = etree.fromstring(theme_part.blob)
    ns = {'a': 'http://schemas.openxmlformats.org/drawingml/2006/main'}
    for color_name in ['hlink', 'folHlink']:
        node = theme_xml.find('.//a:clrScheme/a:'+color_name, ns)
        for child in list(node): node.remove(child)
        etree.SubElement(node, '{'+ns['a']+'}srgbClr', val=PINK.lstrip('#'))
    theme_part._blob = etree.tostring(theme_xml, xml_declaration=True, encoding='UTF-8', standalone=True)
    presentation.save(args.output)
    # Uma cópia simples das notas ajuda quem vai ensaiar sem PowerPoint.
    lines=['NOTAS DO APRESENTADOR — PITCH BRADESCO', '10 slides • 600 segundos', '']
    for index, slide in enumerate(presentation.slides, start=1):
        lines += [f'SLIDE {index:02d}', slide.notes_slide.notes_text_frame.text, '', '='*70, '']
    (HERE/'NOTAS_APRESENTADOR.txt').write_text('\n'.join(lines),encoding='utf-8')
    print(args.output)


if __name__ == '__main__': main()
