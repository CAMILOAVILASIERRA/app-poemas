#!/usr/bin/env python3
# -*- coding: utf-8 -*-
import sys
import re
import json
from pathlib import Path

sys.stdout = open(sys.stdout.fileno(), mode='w', encoding='utf8', buffering=1)

from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH

AUTHOR = "Aura Inés Barón Pineda"
BASE = Path(__file__).parent
POEMAS_DIR = BASE / "poemas"
LIBROS_DIR = BASE / "libros"
OUT_JSON = BASE / "poems_extracted.json"
OUT_KOTLIN = BASE / "SeedData.kt"

BOOK_SKIP_KEYWORDS = [
    "copyright", "isbn", "derechos reservados", "prólogo", "prolog",
    "dedicatoria", "agradecimiento", "índice", "indice", "presentación",
    "introducción", "editorial", "foreword", "prefacio", "epílogo", "contenido"
]

TITLE_SKIP_WORDS = [
    "biografía", "biografi", "autoría", "autora", "coautora", "condecoraci",
    "poemarios", "cuentos", "himnos", "libros publicados", "agradeci",
    "dedico", "aura inés barón", "aura inés", "tagore", "haymo", "manuel vicent",
    "dario lemons", "friedrich", "hölderlin", "león felipe", "rabindranath",
    "la jasa", "baúl de los recuerdos", "travesuras de tobo", "jardines del alma",
    "fundamenta", "haciendo", "todos los derechos", "herederos", "colección"
]

def is_bold(para) -> bool:
    return any(r.bold for r in para.runs if r.text.strip())

def is_italic_only(para) -> bool:
    runs = [r for r in para.runs if r.text.strip()]
    if not runs: return False
    return all(r.italic for r in runs) and not any(r.bold for r in runs)

def is_skip_section(text: str) -> bool:
    t = text.lower().strip()
    return any(kw in t for kw in BOOK_SKIP_KEYWORDS)

def normalize_title(title: str) -> str:
    return re.sub(r'\s+', ' ', title.upper().strip())

def kotlin_escape(s: str) -> str:
    return (s
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "")
        .replace("\t", "    ")
        .replace("$", "\\$")
    )

def extract_poems_from_doc(filepath: Path) -> list:
    try:
        doc = Document(filepath)
    except Exception as e:
        print(f"ERROR abriendo {filepath.name}: {e}")
        return []

    poems = []
    current_title = None
    current_epigraph_lines = []
    current_body_lines = []
    epigraph_phase = False

    def save_current():
        nonlocal current_title, current_epigraph_lines, current_body_lines
        if current_title and current_body_lines:
            body_clean = "\n".join(current_body_lines).strip()
            if body_clean:
                poems.append({
                    "title": current_title,
                    "epigraph": "\n".join(current_epigraph_lines),
                    "body": body_clean,
                    "signature": AUTHOR
                })
        current_title = None
        current_epigraph_lines = []
        current_body_lines = []

    for para in doc.paragraphs:
        text = para.text.strip()
        bold = is_bold(para)
        italic = is_italic_only(para)
        align = para.alignment
        is_right = align == WD_ALIGN_PARAGRAPH.RIGHT
        is_center = align == WD_ALIGN_PARAGRAPH.CENTER
        
        words = text.split()
        is_caps = text.isupper() and any(c.isalpha() for c in text)

        # Skip gigantic fonts (cover pages)
        sz = next((r.font.size.pt for r in para.runs if r.text.strip() and r.font.size), 0)
        if sz >= 20: continue

        if not text:
            if current_title and current_body_lines:
                current_body_lines.append("") # preserve empty lines in body
            epigraph_phase = False
            continue

        # TITLE DETECTION
        is_title = False
        if len(words) < 12 and not is_skip_section(text):
            if bold:
                is_title = True
            elif is_caps and is_center:
                is_title = True

        if is_title:
            save_current()
            current_title = text
            epigraph_phase = True
            continue

        # If inside a poem
        if current_title:
            # Epigraph could be RIGHT / ITALIC / starting with quote
            if epigraph_phase and (is_right or italic or text.startswith('"') or text.startswith('“') or text.startswith('«')):
                current_epigraph_lines.append(text)
            else:
                epigraph_phase = False
                
                # Check for year at the end, sometimes it's right-aligned dates
                if is_right and re.match(r'^20\d\d$', text):
                    continue # It's just a year signature, skip it
                    
                current_body_lines.append(text)

    save_current()
    return poems

def quality_filter(poems: list) -> list:
    valid = []
    for poem in poems:
        t_low = poem["title"].lower()
        if any(kw in t_low for kw in TITLE_SKIP_WORDS): continue
        if poem["title"].endswith(":"): continue
        
        real_lines = [l for l in poem["body"].split("\n") if l.strip()]
        if len(real_lines) < 3: continue
        
        valid.append(poem)
    return valid

def extract_book_from_doc(filepath: Path) -> dict:
    doc = Document(filepath)
    book_title = filepath.stem.replace("LIBRO", "").replace("ULTIMA VERSION", "").strip()
    book_author = AUTHOR
    book_description = ""
    
    for p in doc.paragraphs[:20]:
        t = p.text.strip()
        sz = next((r.font.size.pt for r in p.runs if r.text.strip() and r.font.size), 0)
        if not t: continue
        if not book_title and sz >= 20: book_title = t
        if not book_description and len(t) > 40 and not is_skip_section(t):
            book_description = t[:200]
            
    poems = extract_poems_from_doc(filepath)
    return {
        "title": book_title,
        "author": book_author,
        "description": book_description,
        "poems": poems
    }

def main():
    all_poems = []
    all_books = []
    for fp in POEMAS_DIR.glob("*.docx"):
        extracted = extract_poems_from_doc(fp)
        extracted = quality_filter(extracted)
        all_poems.extend(extracted)

    for fp in LIBROS_DIR.glob("*.docx"):
        book = extract_book_from_doc(fp)
        book["poems"] = quality_filter(book["poems"])
        all_books.append(book)

    # Deduplicate unique single poems
    seen = {}
    unique_poems = []
    for p in all_poems:
        k = normalize_title(p["title"])
        if k not in seen:
            seen[k] = True
            unique_poems.append(p)

    # Output Kotlin
    lines = [
        "package com.poemas.app.data",
        "object SeedData {",
        "    val poems: List<SeedPoem> = listOf("
    ]
    for p in unique_poems:
        lines.append(f'        SeedPoem("{kotlin_escape(p["title"])}", "{kotlin_escape(p["epigraph"])}", "{kotlin_escape(p["body"])}", "{kotlin_escape(p["signature"])}"),')
    lines.append("    )")
    lines.append("    val books: List<SeedBook> = listOf(")
    
    for b in all_books:
        lines.append(f'        SeedBook("{kotlin_escape(b["title"])}", "{kotlin_escape(b["author"])}", "{kotlin_escape(b["description"])}", listOf(')
        for p in b["poems"]:
            lines.append(f'            SeedPoem("{kotlin_escape(p["title"])}", "{kotlin_escape(p["epigraph"])}", "{kotlin_escape(p["body"])}", "{kotlin_escape(p["signature"])}"),')
        lines.append('        )),')
    
    lines.append("    )")
    lines.append("}")
    lines.append("data class SeedPoem(val title: String, val epigraph: String, val body: String, val signature: String)")
    lines.append("data class SeedBook(val title: String, val author: String, val description: String, val poems: List<SeedPoem>)")

    with open(OUT_KOTLIN, "w", encoding="utf-8") as f:
        f.write("\n".join(lines))
        
    print(f"POEMAS: {len(unique_poems)}")
    for b in all_books:
        print(f"LIBRO: {b['title']} -> {len(b['poems'])} poemas")

if __name__ == "__main__":
    main()
