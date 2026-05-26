#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Extractor de Poemas y Libros desde archivos Word - v2
Lógica basada en análisis real de documentos:
- TITULO = párrafo BOLD (y generalmente CENTER)
- EPIGRAFE = párrafos en RIGHT o ITALIC después del título (antes del cuerpo)
- CUERPO = párrafos CENTER no bold hasta el siguiente título
- Separador entre poemas = múltiples líneas vacías (~4+) o fin de página
"""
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
    "introducción", "editorial", "foreword", "prefacio", "epílogo"
]

# Palabras en el TÍTULO que indican que no es un poema
TITLE_SKIP_WORDS = [
    "biografía", "biografi", "autoría", "autora", "coautora", "condecoraci",
    "poemarios", "cuentos", "himnos", "libros publicados", "agradeci",
    "dedico", "aura inés barón", "tagore", "haymo", "manuel vicent",
    "dario lemons", "friedrich", "hölderlin", "león felipe", "rabindranath",
    "la jasa", "baúl de los recuerdos", "travesuras de tobo", "jardines del alma",
    "fundamenta", "haciendo"
]

# ─── Helpers ────────────────────────────────────────────────

def is_bold(para) -> bool:
    return any(r.bold for r in para.runs if r.text.strip())

def is_italic_only(para) -> bool:
    runs = [r for r in para.runs if r.text.strip()]
    if not runs:
        return False
    return all(r.italic for r in runs) and not any(r.bold for r in runs)

def font_size_pt(para) -> float:
    for r in para.runs:
        if r.text.strip() and r.font.size:
            return r.font.size.pt
    return 0.0

def alignment(para):
    return para.alignment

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

# ─── Extractores ────────────────────────────────────────────────

def extract_poems_from_doc(filepath: Path) -> list:
    """
    Extrae todos los poemas de un Word.
    Regla: un NUEVO POEMA comienza con un párrafo BOLD.
    El cuerpo es todo lo que sigue hasta el próximo BOLD o fin de doc.
    Epígrafe: si después del título hay líneas RIGHT-aligned o italic (antes del primer verso).
    """
    try:
        doc = Document(filepath)
    except Exception as e:
        print(f"  ERROR abriendo {filepath.name}: {e}")
        return []

    all_paras = doc.paragraphs
    poems = []
    current_title = None
    current_epigraph_lines = []
    current_body_lines = []
    epigraph_phase = False  # True = aún podemos estar recibiendo el epígrafe

    def save_current():
        nonlocal current_title, current_epigraph_lines, current_body_lines
        if current_title and current_body_lines:
            body = "\n".join(current_body_lines).strip()
            if body:
                poems.append({
                    "title": current_title,
                    "epigraph": " / ".join(current_epigraph_lines),
                    "body": body,
                    "signature": AUTHOR
                })
        current_title = None
        current_epigraph_lines = []
        current_body_lines = []

    for para in all_paras:
        text = para.text.strip()
        sz = font_size_pt(para)
        bold = is_bold(para)
        italic = is_italic_only(para)
        align = alignment(para)
        is_right = align == WD_ALIGN_PARAGRAPH.RIGHT

        # Saltar párrafos muy grandes (títulos de sección / portada)
        if sz >= 20:
            continue

        # Párrafo vacío
        if not text:
            if current_title and current_body_lines:
                # Línea vacía dentro de un poema → parte del cuerpo
                current_body_lines.append("")
            epigraph_phase = False
            continue

        # Título: bold y no es una línea de sección a saltar
        if bold and not is_skip_section(text):
            save_current()
            current_title = text
            epigraph_phase = True
            continue

        # Si estamos dentro de un poema
        if current_title:
            # Epígrafe: RIGHT-aligned o itálica, justo después del título, antes del primer verso
            if epigraph_phase and (is_right or italic):
                current_epigraph_lines.append(text)
                continue
            else:
                epigraph_phase = False
                current_body_lines.append(text)
        # else: ignorar texto antes del primer título

    save_current()
    print(f"  [{filepath.name}] {len(poems)} poemas")
    return poems


def quality_filter(poems: list) -> list:
    """Descarta entradas que no son poemas reales."""
    valid = []
    skipped = []
    for poem in poems:
        title_low = poem["title"].lower()
        # Descartar por título
        if any(kw in title_low for kw in TITLE_SKIP_WORDS):
            skipped.append(poem["title"])
            continue
        # Descartar si el cuerpo tiene menos de 3 versos reales
        real_lines = [l for l in poem["body"].split("\n") if l.strip()]
        if len(real_lines) < 3:
            skipped.append(poem["title"])
            continue
        # Descartar si el título contiene dos puntos (lista/sección)
        if poem["title"].endswith(":"):
            skipped.append(poem["title"])
            continue
        # El título no debe ser más de 8 palabras si tiene sólo texto prosa (sin versos)
        valid.append(poem)
    if skipped:
        print(f"  Filtros de calidad eliminaron: {len(skipped)}")
    return valid


def extract_book_from_doc(filepath: Path) -> dict | None:
    """
    Extrae un libro completo: metadata + poemas.
    """
    try:
        doc = Document(filepath)
    except Exception as e:
        print(f"  ERROR abriendo {filepath.name}: {e}")
        return None

    paras = doc.paragraphs
    book_title = ""
    book_author = AUTHOR
    book_description = ""

    # La portada: primeros párrafos antes del índice/primer poema
    for p in paras[:15]:
        text = p.text.strip()
        sz = font_size_pt(p)
        if not text:
            continue
        if sz >= 30 and not book_title:
            book_title = text
            continue
        if sz >= 16 and not book_title:
            book_title = text
            continue
        t_low = text.lower()
        if ("barón" in t_low or "baron" in t_low or "aura" in t_low) and not book_author:
            book_author = text
            continue
        if not book_description and len(text) > 30 and not is_skip_section(text):
            book_description = text[:200]

    if not book_title:
        book_title = filepath.stem

    poems = extract_poems_from_doc(filepath)
    print(f"  LIBRO: '{book_title}' → {len(poems)} poemas")
    return {
        "title": book_title,
        "author": book_author or AUTHOR,
        "description": book_description,
        "poems": poems
    }


def deduplicate_poems(poems: list) -> list:
    seen = {}
    unique = []
    removed = 0
    for poem in poems:
        key = normalize_title(poem["title"])
        if key not in seen:
            seen[key] = True
            unique.append(poem)
        else:
            removed += 1
    print(f"  Duplicados eliminados: {removed} → {len(unique)} únicos")
    return unique


def generate_kotlin(all_poems: list, all_books: list) -> str:
    lines = []
    lines.append("package com.poemas.app.data")
    lines.append("")
    lines.append("/**")
    lines.append(" * Datos precargados — generado automáticamente.")
    lines.append(f" * {len(all_poems)} poemas | {len(all_books)} libros")
    lines.append(f" * Autora: {AUTHOR}")
    lines.append(" */")
    lines.append("object SeedData {")
    lines.append("")
    lines.append("    val poems: List<SeedPoem> = listOf(")
    for poem in all_poems:
        t = kotlin_escape(poem["title"])
        e = kotlin_escape(poem.get("epigraph", ""))
        b = kotlin_escape(poem["body"])
        s = kotlin_escape(poem["signature"])
        lines.append(f'        SeedPoem("{t}", "{e}", "{b}", "{s}"),')
    lines.append("    )")
    lines.append("")
    lines.append("    val books: List<SeedBook> = listOf(")
    for book in all_books:
        bt = kotlin_escape(book["title"])
        ba = kotlin_escape(book["author"])
        bd = kotlin_escape(book.get("description", ""))
        lines.append(f'        SeedBook(')
        lines.append(f'            title = "{bt}",')
        lines.append(f'            author = "{ba}",')
        lines.append(f'            description = "{bd}",')
        lines.append(f'            poems = listOf(')
        for poem in book.get("poems", []):
            t = kotlin_escape(poem["title"])
            e = kotlin_escape(poem.get("epigraph", ""))
            b = kotlin_escape(poem["body"])
            s = kotlin_escape(poem["signature"])
            lines.append(f'                SeedPoem("{t}", "{e}", "{b}", "{s}"),')
        lines.append(f'            )')
        lines.append(f'        ),')
    lines.append("    )")
    lines.append("}")
    lines.append("")
    lines.append("data class SeedPoem(val title: String, val epigraph: String, val body: String, val signature: String)")
    lines.append("data class SeedBook(val title: String, val author: String, val description: String, val poems: List<SeedPoem>)")
    return "\n".join(lines)


# ─── Main ────────────────────────────────────────────────────

def main():
    print("EXTRACTOR DE POEMAS v2")
    print("=" * 50)

    all_poems = []
    all_books = []

    print(f"\nProcesando POEMAS ({POEMAS_DIR.name})...")
    for fp in sorted(POEMAS_DIR.glob("*.docx")):
        poems = extract_poems_from_doc(fp)
        poems = quality_filter(poems)
        all_poems.extend(poems)

    print(f"\nProcesando LIBROS ({LIBROS_DIR.name})...")
    for fp in sorted(LIBROS_DIR.glob("*.docx")):
        book = extract_book_from_doc(fp)
        if book:
            book["poems"] = quality_filter(book["poems"])
            all_books.append(book)

    print(f"\nDeduplicando poemas individuales ({len(all_poems)} total)...")
    all_poems = deduplicate_poems(all_poems)

    data = {"poems": all_poems, "books": all_books}
    with open(OUT_JSON, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
    print(f"\nJSON guardado: {OUT_JSON.name}")

    kotlin_code = generate_kotlin(all_poems, all_books)
    with open(OUT_KOTLIN, "w", encoding="utf-8") as f:
        f.write(kotlin_code)
    print(f"Kotlin guardado: {OUT_KOTLIN.name}")

    print(f"\nRESUMEN:")
    print(f"  Poemas individuales: {len(all_poems)}")
    print(f"  Libros: {len(all_books)}")
    for b in all_books:
        print(f"    - {b['title']}: {len(b['poems'])} poemas")

if __name__ == "__main__":
    main()
