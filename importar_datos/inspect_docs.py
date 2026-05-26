#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Inspeccionador de estructura de documentos Word
"""
import sys
sys.stdout = open(sys.stdout.fileno(), mode='w', encoding='utf8', buffering=1)

from pathlib import Path
from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH

def inspect(path):
    doc = Document(path)
    print(f"\n{'='*60}")
    print(f"ARCHIVO: {path.name}")
    print(f"{'='*60}")
    for i, p in enumerate(doc.paragraphs[:80]):
        text = p.text.strip()
        if not text:
            print(f"  [{i:03}] <VACIO>")
            continue
        bold = any(r.bold for r in p.runs if r.text.strip())
        italic = any(r.italic for r in p.runs if r.text.strip())
        align = str(p.alignment)
        size_info = ""
        for r in p.runs:
            if r.text.strip() and r.font.size:
                size_info = f" sz={r.font.size.pt:.0f}"
                break
        flags = []
        if bold: flags.append("BOLD")
        if italic: flags.append("ITALIC")
        flags_str = " ".join(flags)
        preview = text[:60]
        print(f"  [{i:03}] {flags_str:15} | {align:30} | {size_info:5} | {preview}")

base = Path(".")
files = [
    base / "poemas" / "Todos Los Poemas-ACTUALIZADO SEPTIEMBRE 2024.docx",
    base / "poemas" / "Poemas.docx",
    base / "libros" / "Libro Memorias en el Tiempo.docx",
]
for f in files:
    if f.exists():
        inspect(f)
