#!/usr/bin/env python3
"""Gera o dossiê final em PDF, com capa, sumário e navegação.

Dependências: tools/requirements-documentos.txt e fontes DejaVu.
Fonte editorial: docs/DOSSIE_TECNICO_FINAL.md.
Uso: python tools/gerar_dossie_final.py
"""
from pathlib import Path
import html
import re

import gerar_documentos as base
from reportlab.lib import colors
from reportlab.lib.enums import TA_CENTER
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.platypus import (
    BaseDocTemplate, Frame, PageTemplate, PageBreak, Paragraph, Spacer,
    Preformatted, Table, TableStyle, Flowable, CondPageBreak,
)
from reportlab.platypus.tableofcontents import TableOfContents

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "docs/DOSSIE_TECNICO_FINAL.md"
OUTPUT = ROOT / "docs/arquivos/Dossie_Tecnico_Final_Bradesco_2026_2.pdf"
RED = colors.HexColor("#CC092F")
INK = colors.HexColor("#20212A")
MUTED = colors.HexColor("#626670")
W = A4[0] - 104

for name, filename in (("DossierSerif", "DejaVuSerif.ttf"), ("DossierSerif-Bold", "DejaVuSerif-Bold.ttf")):
    pdfmetrics.registerFont(TTFont(name, str(base.FONTDIR / filename)))

ST = {
    "body": ParagraphStyle("DossierBody", fontName="DejaVu", fontSize=10.2, leading=14.8, textColor=INK, spaceAfter=7, allowWidows=0, allowOrphans=0),
    "chapter": ParagraphStyle("DossierChapter", fontName="DossierSerif-Bold", fontSize=14.6, leading=19.5, textColor=RED, spaceBefore=15, spaceAfter=10, keepWithNext=True),
    "sub": ParagraphStyle("DossierSub", fontName="DejaVu-Bold", fontSize=10.3, leading=14.5, textColor=INK, spaceBefore=9, spaceAfter=6, keepWithNext=True),
    "cell": ParagraphStyle("DossierCell", fontName="DejaVu", fontSize=8.1, leading=11.2, textColor=INK, allowWidows=0, allowOrphans=0),
    "covercourse": ParagraphStyle("CoverCourse", fontName="DossierSerif-Bold", fontSize=11.5, leading=16, textColor=INK, alignment=TA_CENTER),
    "covertitle": ParagraphStyle("CoverTitle", fontName="DossierSerif-Bold", fontSize=29, leading=36, textColor=INK, alignment=TA_CENTER),
    "coversub": ParagraphStyle("CoverSubtitle", fontName="DossierSerif", fontSize=17.5, leading=24, textColor=RED, alignment=TA_CENTER),
    "covermeta": ParagraphStyle("CoverMetadata", fontName="DejaVu", fontSize=9.1, leading=15, textColor=MUTED, alignment=TA_CENTER),
    "coverlink": ParagraphStyle("CoverLink", fontName="DejaVu", fontSize=8.1, leading=13, textColor=RED, alignment=TA_CENTER),
}


def para_at(canvas, text, style, y):
    p = Paragraph(text, style)
    _, height = p.wrap(W, 1000)
    p.drawOn(canvas, 0, y - height)
    return y - height


class Cover(Flowable):
    def __init__(self):
        super().__init__()
        self.width = W
        self.height = A4[1] - 121

    def draw(self):
        c, h = self.canv, self.height
        para_at(c, "RESIDÊNCIA EM SOFTWARE &amp; IA", ST["covercourse"], h - 24)
        para_at(c, "PROJETO ACADÊMICO GROWUP · SEMESTRE 2026.2", ST["covermeta"], h - 51)
        para_at(c, "Projeto Bradesco<br/>Financiamentos", ST["covertitle"], h - 150)
        para_at(c, "Dossiê Técnico e Acadêmico Final", ST["coversub"], h - 245)
        c.setStrokeColor(RED)
        c.setLineWidth(1.4)
        c.line(W / 2 - 70, h - 295, W / 2 + 70, h - 295)
        para_at(c, "Documentação do projeto, instalação, operação e evidências<br/>28 de novembro de 2026", ST["covermeta"], h - 332)
        para_at(c, "<a href='https://projeto-bradesco-entrega-final.vercel.app' color='#CC092F'>projeto-bradesco-entrega-final.vercel.app</a>", ST["coverlink"], h - 412)
        para_at(c, "<a href='https://github.com/leoanardokb/projeto-bradesco-entrega-final-2026-2' color='#CC092F'>github.com/leoanardokb/projeto-bradesco-entrega-final-2026-2</a>", ST["coverlink"], h - 437)
        para_at(c, "MVP acadêmico, sem vínculo com uma operação bancária real.<br/>A apresentação permanece disponível em PDF separado.", ST["covermeta"], 118)


class Architecture(Flowable):
    def __init__(self):
        super().__init__()
        self.width, self.height = W, 100

    def draw(self):
        c = self.canv
        boxw, gap = 106, (W - 4 * 106) / 3
        labels = [("Navegador", "Interface do usuário"), ("Next.js / Nginx", "Telas e arquivos"), ("Spring Boot", "API e regras"), ("H2 / PostgreSQL", "Dados persistidos")]
        for i, (top, bottom) in enumerate(labels):
            x = i * (boxw + gap)
            c.setFillColor(colors.HexColor("#FBF1F3"))
            c.setStrokeColor(colors.HexColor("#D6B9C0"))
            c.roundRect(x, 30, boxw, 49, 5, stroke=1, fill=1)
            c.setFillColor(INK)
            c.setFont("DejaVu-Bold", 8.4)
            c.drawCentredString(x + boxw / 2, 59, top)
            c.setFont("DejaVu", 7)
            c.drawCentredString(x + boxw / 2, 43, bottom)
            if i < 3:
                start, end = x + boxw + 3, x + boxw + gap - 3
                c.setStrokeColor(RED)
                c.line(start, 54, end, 54)
                c.line(end - 3, 57, end, 54)
                c.line(end - 3, 51, end, 54)
        c.setFillColor(MUTED)
        c.setFont("DejaVu", 7)
        c.drawString(0, 10, "Figura 1 — Fluxo lógico; H2 no ambiente local e PostgreSQL Neon na publicação.")


def page(canvas, doc):
    canvas.saveState()
    if doc.page > 1:
        canvas.setFont("DejaVu", 7.3)
        canvas.setFillColor(MUTED)
        canvas.drawString(52, A4[1] - 31, "BRADESCO · FINANCIAMENTOS")
        canvas.drawRightString(A4[0] - 52, A4[1] - 31, "Dossiê técnico e acadêmico final")
        canvas.setStrokeColor(RED)
        canvas.setLineWidth(0.7)
        canvas.line(52, A4[1] - 40, A4[0] - 52, A4[1] - 40)
    canvas.setFont("DejaVu", 7.1)
    canvas.setFillColor(MUTED)
    canvas.drawString(52, 24, "Projeto acadêmico · Residência em Software & IA · 2026.2")
    canvas.drawRightString(A4[0] - 52, 24, str(doc.page))
    canvas.restoreState()


class Dossier(BaseDocTemplate):
    def __init__(self, *args, **kwargs):
        super().__init__(*args, **kwargs)
        frame = Frame(52, 46, W, A4[1] - 105, leftPadding=0, rightPadding=0, topPadding=0, bottomPadding=0)
        self.addPageTemplates(PageTemplate(id="dossier", frames=frame, onPage=page))

    def afterFlowable(self, flowable):
        if hasattr(flowable, "bookmark_key"):
            key, title = flowable.bookmark_key, flowable.heading_text
            self.canv.bookmarkPage(key)
            self.canv.addOutlineEntry(title, key, 0, False)
            self.notify("TOCEntry", (0, html.escape(title), self.page, key))


def inline(value):
    # Markdown soft line breaks are spaces in prose; preserve real hard breaks.
    if value.children:
        for child in value.children:
            if child.type == "softbreak":
                child.type, child.content = "text", " "
    return base.rich(value)


def table(rows):
    n = len(rows[0])
    header = [base.plain(x).lower() for x in rows[0]]
    if n == 2:
        ratios = [0.4, 0.6]
    elif n == 3 and any("rota" in h or "endpoint" in h for h in header):
        ratios = [0.19, 0.53, 0.28]
    elif n == 3:
        ratios = [0.21, 0.34, 0.45]
    elif n == 4:
        ratios = [0.17, 0.23, 0.26, 0.34]
    else:
        ratios = [1 / n] * n
    grid = [[Paragraph(inline(cell), ST["cell"]) for cell in row] for row in rows]
    t = Table(grid, colWidths=[W * r for r in ratios], repeatRows=1, hAlign="LEFT")
    t.setStyle(TableStyle([
        ("BACKGROUND", (0, 0), (-1, 0), colors.HexColor("#F5E5E9")),
        ("ROWBACKGROUNDS", (0, 1), (-1, -1), [colors.white, colors.HexColor("#F7F8FA")]),
        ("GRID", (0, 0), (-1, -1), 0.35, colors.HexColor("#D8D9DD")),
        ("VALIGN", (0, 0), (-1, -1), "TOP"),
        ("LEFTPADDING", (0, 0), (-1, -1), 6),
        ("RIGHTPADDING", (0, 0), (-1, -1), 6),
        ("TOPPADDING", (0, 0), (-1, -1), 6),
        ("BOTTOMPADDING", (0, 0), (-1, -1), 6),
    ]))
    return t


def render():
    doc = Dossier(str(OUTPUT), pagesize=A4, title="Projeto Bradesco — Dossiê Técnico e Acadêmico Final", author="Equipe Projeto Bradesco", subject="Entrega final 2026.2 e documentação transferida do README")
    toc = TableOfContents()
    toc.levelStyles = [ParagraphStyle("DossierTOC", fontName="DejaVu", fontSize=10.1, leading=16, leftIndent=0, rightIndent=18, firstLineIndent=0, spaceBefore=10, textColor=INK)]
    flow = [Cover(), PageBreak(), Paragraph("Sumário", ST["chapter"]), Spacer(1, 16), toc, PageBreak()]
    chapter = 0
    for kind, value, listed in base.elements(base.MD.parse(SOURCE.read_text(encoding="utf-8"))):
        if kind == "h1":
            continue
        if kind == "h2":
            chapter += 1
            flow.append(CondPageBreak(125))
            p = Paragraph(inline(value), ST["chapter"])
            p.bookmark_key = f"chapter-{chapter}"
            p.heading_text = base.plain(value)
            flow.append(p)
            if p.heading_text.startswith("2."):
                flow.append(Architecture())
        elif kind.startswith("h"):
            flow.append(Paragraph(inline(value), ST["sub"]))
        elif kind == "p":
            p = Paragraph(("• " if listed else "") + inline(value), ST["body"])
            text = base.plain(value).strip()
            if text.endswith(":") and len(text) < 160:
                p.keepWithNext = True
            flow.append(p)
        elif kind == "code":
            widest = max((pdfmetrics.stringWidth(line, "DejaVuMono", 8) for line in value.splitlines()), default=1)
            size = min(8, 8 * (W - 18) / max(1, widest))
            if size < 6.5:
                raise ValueError("Bloco de código muito largo: revisar diagramação sem alterar os comandos.")
            style = ParagraphStyle("DossierCode", fontName="DejaVuMono", fontSize=size, leading=size * 1.42, textColor=INK)
            block = Table([[Preformatted(value, style)]], colWidths=[W])
            block.setStyle(TableStyle([
                ("BACKGROUND", (0, 0), (-1, -1), colors.HexColor("#F1F2F5")),
                ("BOX", (0, 0), (-1, -1), 0.35, colors.HexColor("#D8D9DD")),
                ("LEFTPADDING", (0, 0), (-1, -1), 8),
                ("RIGHTPADDING", (0, 0), (-1, -1), 8),
                ("TOPPADDING", (0, 0), (-1, -1), 7),
                ("BOTTOMPADDING", (0, 0), (-1, -1), 7),
            ]))
            before = Spacer(1, 4)
            before.keepWithNext = True
            flow.extend([before, block, Spacer(1, 10)])
        elif kind == "table":
            flow.extend([table(value), Spacer(1, 9)])
    doc.multiBuild(flow)
    print(OUTPUT)


if __name__ == "__main__":
    render()
