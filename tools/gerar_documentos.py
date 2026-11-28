#!/usr/bin/env python3
"""Renderiza os documentos da entrega em PDF e DOCX.

python -m pip install -r tools/requirements-documentos.txt
python tools/gerar_documentos.py
Requer as fontes DejaVu Sans, disponíveis no Linux e no backend do projeto.
"""
from pathlib import Path
import html
import os
import re
import sys

extra = os.environ.get("BRADESCO_DOC_PYTHONPATH")
if extra:
    sys.path.insert(0, extra)

from markdown_it import MarkdownIt
from reportlab.lib import colors
from reportlab.lib.enums import TA_LEFT
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle, getSampleStyleSheet
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.platypus import (
    SimpleDocTemplate, Paragraph, Spacer, Preformatted, Table, TableStyle,
    ListFlowable, ListItem,
)
from docx import Document
from docx.shared import Cm, Pt, RGBColor
from docx.oxml import OxmlElement
from docx.oxml.ns import qn

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "docs" / "arquivos"
OUT.mkdir(parents=True, exist_ok=True)
FONTDIR = Path(os.environ.get("BRADESCO_FONTS", "/usr/share/fonts/truetype/dejavu"))
for name, filename in (
    ("DejaVu", "DejaVuSans.ttf"),
    ("DejaVu-Bold", "DejaVuSans-Bold.ttf"),
    ("DejaVu-Oblique", "DejaVuSans-Oblique.ttf"),
    ("DejaVu-BoldOblique", "DejaVuSans-BoldOblique.ttf"),
    ("DejaVuMono", "DejaVuSansMono.ttf"),
):
    pdfmetrics.registerFont(TTFont(name, str(FONTDIR / filename)))
pdfmetrics.registerFontFamily("DejaVu", normal="DejaVu", bold="DejaVu-Bold", italic="DejaVu-Oblique", boldItalic="DejaVu-BoldOblique")

RED = colors.HexColor("#CC0033")
INK = colors.HexColor("#20212A")
MUTED = colors.HexColor("#60636E")
STYLES = {
    "body": ParagraphStyle("body", fontName="DejaVu", fontSize=9.1, leading=13.1, textColor=INK, spaceAfter=7),
    "h1": ParagraphStyle("h1", fontName="DejaVu-Bold", fontSize=21, leading=26, textColor=RED, spaceAfter=15, keepWithNext=True),
    "h2": ParagraphStyle("h2", fontName="DejaVu-Bold", fontSize=13.1, leading=17, textColor=RED, spaceBefore=13, spaceAfter=8, keepWithNext=True),
    "h3": ParagraphStyle("h3", fontName="DejaVu-Bold", fontSize=10.5, leading=14.5, textColor=INK, spaceBefore=8, spaceAfter=6, keepWithNext=True),
    "cell": ParagraphStyle("cell", fontName="DejaVu", fontSize=7.9, leading=11, textColor=INK),
    "code": ParagraphStyle("code", fontName="DejaVuMono", fontSize=7, leading=10, textColor=INK, backColor=colors.HexColor("#F1F2F5"), borderPadding=7, spaceAfter=8),
}
MD = MarkdownIt("default", {"html": False})


def plain(token):
    if token.children:
        return "".join(c.content if c.type != "softbreak" else "\n" for c in token.children)
    return token.content


def rich(token):
    result = []
    for c in token.children or []:
        if c.type in ("text", "code_inline"):
            if c.type == "text" and not any(x.startswith("<a ") for x in result[max((j for j,x in enumerate(result) if x == "</a>"), default=-1)+1:]):
                parts = re.split(r"(https?://[^\s<>]+)", c.content)
                for part in parts:
                    if part.startswith(("https://", "http://")):
                        url = part.rstrip(".,;")
                        result.append('<a color="#A10029" href="' + html.escape(url, quote=True) + '">' + html.escape(url) + '</a>' + html.escape(part[len(url):]))
                    else:
                        result.append(html.escape(part))
            else:
                result.append(html.escape(c.content))
        elif c.type in ("softbreak", "hardbreak"):
            result.append("<br/>")
        elif c.type == "strong_open": result.append("<b>")
        elif c.type == "strong_close": result.append("</b>")
        elif c.type == "em_open": result.append("<i>")
        elif c.type == "em_close": result.append("</i>")
        elif c.type == "link_open":
            href = c.attrGet("href") or ""
            result.append('<a color="#A10029" href="' + html.escape(href, quote=True) + '">' if href.startswith(("http://", "https://")) else "<u>")
        elif c.type == "link_close":
            # Match the actual opening tag, including relative links.
            last_a = max((i for i, x in enumerate(result) if x.startswith("<a ") or x == "<u>"), default=-1)
            result.append("</a>" if last_a >= 0 and result[last_a].startswith("<a ") else "</u>")
    return "".join(result) or html.escape(token.content)


def elements(tokens):
    """Yield headings, paragraphs, fences and tables with no Markdown markup."""
    i = 0
    list_depth = 0
    while i < len(tokens):
        t = tokens[i]
        if t.type in ("bullet_list_open", "ordered_list_open"):
            list_depth += 1
        elif t.type in ("bullet_list_close", "ordered_list_close"):
            list_depth -= 1
        elif t.type == "heading_open":
            yield "h" + t.tag[1:], tokens[i + 1], False
            i += 2
        elif t.type == "paragraph_open":
            yield "p", tokens[i + 1], list_depth > 0
            i += 2
        elif t.type in ("fence", "code_block"):
            yield "code", t.content.rstrip(), False
        elif t.type == "table_open":
            rows, row = [], []
            i += 1
            while tokens[i].type != "table_close":
                if tokens[i].type == "tr_open": row = []
                elif tokens[i].type == "inline": row.append(tokens[i])
                elif tokens[i].type == "tr_close": rows.append(row)
                i += 1
            yield "table", rows, False
        i += 1


def footer(canvas, doc):
    canvas.saveState()
    width, height = A4
    canvas.setStrokeColor(RED)
    canvas.setLineWidth(1.5)
    canvas.line(43, height - 31, width - 43, height - 31)
    canvas.setFont("DejaVu", 7)
    canvas.setFillColor(MUTED)
    canvas.drawString(43, 25, "Projeto acadêmico • Bradesco | Residência em Software & IA 2026.2")
    canvas.drawRightString(width - 43, 25, str(doc.page))
    canvas.restoreState()


def render(source, basename, compact=False):
    tokens = MD.parse(source.read_text(encoding="utf-8"))
    flow = []
    document = Document()
    section = document.sections[0]
    section.page_height, section.page_width = Cm(29.7), Cm(21)
    section.top_margin, section.bottom_margin = Cm(1.7), Cm(1.7)
    section.left_margin, section.right_margin = Cm(1.6), Cm(1.6)
    normal = document.styles["Normal"]
    normal.font.name = "DejaVu Sans"
    normal.font.size = Pt(9.3 if compact else 10)
    normal.paragraph_format.space_after = Pt(6)
    for level in range(1, 4):
        style = document.styles[f"Heading {level}"]
        style.font.name = "DejaVu Sans"
        style.font.color.rgb = RGBColor.from_string("CC0033")
    document.core_properties.author = "Equipe Projeto Bradesco"
    document.core_properties.title = basename.replace("_", " ")
    document.core_properties.subject = "Entrega Final — Residência em Software & IA"
    h = section.header.paragraphs[0]
    h.text = "BRADESCO  |  PROJETO ACADÊMICO"
    h.style = document.styles["Caption"]
    f = section.footer.paragraphs[0]
    f.text = "Residência em Software & IA 2026.2  •  "
    field = OxmlElement("w:fldSimple")
    field.set(qn("w:instr"), "PAGE")
    f._p.append(field)
    for kind, value, is_list in elements(tokens):
        if kind.startswith("h"):
            level = min(int(kind[1:]), 3)
            flow.append(Paragraph(rich(value), STYLES["h" + str(level)]))
            document.add_heading(plain(value), level=level)
        elif kind == "p":
            prefix = "• " if is_list else ""
            flow.append(Paragraph(prefix + rich(value), STYLES["body"]))
            para = document.add_paragraph(prefix + plain(value))
        elif kind == "code":
            # Wrapping avoids clipping copied shell commands and formulas.
            import textwrap
            wrapped = "\n".join("\n".join(textwrap.wrap(line, 100, replace_whitespace=False, drop_whitespace=False)) or "" for line in value.splitlines())
            flow.append(Preformatted(wrapped, STYLES["code"]))
            para = document.add_paragraph(value)
            for run in para.runs:
                run.font.name = "DejaVu Sans Mono"
                run.font.size = Pt(8)
        elif kind == "table":
            cols = len(value[0])
            usable = A4[0] - 86
            ratios = {2: [0.35, 0.65], 3: [0.19, 0.22, 0.59], 4: [0.16, 0.22, 0.25, 0.37]}.get(cols, [1 / cols] * cols)
            rows = [[Paragraph(rich(cell), STYLES["cell"]) for cell in row] for row in value]
            table = Table(rows, colWidths=[usable * r for r in ratios], repeatRows=1, hAlign="LEFT")
            table.setStyle(TableStyle([
                ("BACKGROUND", (0, 0), (-1, 0), colors.HexColor("#F8E9ED")),
                ("ROWBACKGROUNDS", (0, 1), (-1, -1), [colors.white, colors.HexColor("#F8F9FB")]),
                ("GRID", (0, 0), (-1, -1), 0.4, colors.HexColor("#D8DBE0")),
                ("VALIGN", (0, 0), (-1, -1), "TOP"),
                ("LEFTPADDING", (0, 0), (-1, -1), 6),
                ("RIGHTPADDING", (0, 0), (-1, -1), 6),
                ("TOPPADDING", (0, 0), (-1, -1), 6),
                ("BOTTOMPADDING", (0, 0), (-1, -1), 6),
            ]))
            flow.extend([table, Spacer(1, 10)])
            dt = document.add_table(rows=1, cols=cols)
            dt.style = "Light Shading Accent 1"
            for j, cell in enumerate(value[0]): dt.rows[0].cells[j].text = plain(cell)
            for row in value[1:]:
                cells = dt.add_row().cells
                for j, cell in enumerate(row): cells[j].text = plain(cell)
            document.add_paragraph()
    pdf = OUT / (basename + ".pdf")
    SimpleDocTemplate(str(pdf), pagesize=A4, rightMargin=43, leftMargin=43, topMargin=47, bottomMargin=43, title=document.core_properties.title, author="Equipe Projeto Bradesco").build(flow, onFirstPage=footer, onLaterPages=footer)
    document.save(OUT / (basename + ".docx"))
    print(pdf.relative_to(ROOT))


if __name__ == "__main__":
    for source, name, compact in (
        ("ARTIGOS_DO_PROJETO.md", "Documentacao_Tecnica_Bradesco_2026_2", False),
        ("PROMPTS_FALHOS.md", "Prompts_que_Falharam_1_pagina", True),
        ("prompts/REGISTRO_PROMPTS.md", "Registro_de_Prompts", False),
    ):
        render(ROOT / "docs" / source, name, compact)
