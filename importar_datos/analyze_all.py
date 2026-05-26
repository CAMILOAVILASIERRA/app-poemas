#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Analizador completo - muestra toda la estructura de cada archivo
para poder afinar el extractor.
"""
import sys
sys.stdout = open(sys.stdout.fileno(), mode='w', encoding='utf8', buffering=1)

from pathlib import Path
from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH

BASE = Path(__file__).parent

def show_file(path, max_paras=999):
    doc = Document(path)
    print(f"\n{'='*70}")
    print(f"ARCHIVO: {path.name}")
    print(f"TOTAL PARRAFOS: {len(doc.paragraphs)}")
    print(f"{'='*70}")
    for i, p in enumerate(doc.paragraphs[:max_paras]):
        text = p.text
        if not text.strip():
            print(f"  [{i:04}] <VACÍO>")
            continue
        bold = any(r.bold for r in p.runs if r.text.strip())
        italic = any(r.italic for r in p.runs if r.text.strip())
        align = p.alignment
        sz = 0
        for r in p.runs:
            if r.text.strip() and r.font.size:
                sz = r.font.size.pt
                break
        flags = []
        if bold: flags.append("B")
        if italic: flags.append("I")
        fstr = "/".join(flags) if flags else " "
        astr = {0:"L", 1:"C", 2:"R", 3:"J"}.get(align, "?")
        preview = text.strip()[:80]
        print(f"  [{i:04}] {fstr:<3} {astr} sz={sz:5.1f} | {preview}")

for f in sorted((BASE/"poemas").glob("*.docx")):
    show_file(f)

for f in sorted((BASE/"libros").glob("*.docx")):
    show_file(f, max_paras=120)
