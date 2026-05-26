import sys
sys.stdout = open(sys.stdout.fileno(), mode='w', encoding='utf8', buffering=1)
from docx import Document
doc = Document("libros/LIBRO TRIPTICO LUNAR 2. 0.docx")
for i, p in enumerate(doc.paragraphs[:200]):
    text = p.text.strip()
    if not text: continue
    bold = any(r.bold for r in p.runs if r.text.strip())
    sz = next((r.font.size.pt for r in p.runs if r.font.size and r.text.strip()), 0)
    print(f"{i:03} BOLD:{bold} SZ:{sz} ALIGN:{p.alignment} | {text[:50]}")
