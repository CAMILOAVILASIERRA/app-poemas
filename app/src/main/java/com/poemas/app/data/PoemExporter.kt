package com.poemas.app.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.math.BigInteger
import org.apache.poi.xwpf.usermodel.BreakType
import org.apache.poi.xwpf.usermodel.ParagraphAlignment
import org.apache.poi.xwpf.usermodel.UnderlinePatterns
import org.apache.poi.xwpf.usermodel.XWPFDocument
import org.apache.poi.xwpf.usermodel.XWPFParagraph

object PoemExporter {

    private const val MIME_DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    private const val FONT_SERIF = "Times New Roman"
    private const val INK = "241C18"
    private const val WINE = "6E263D"
    private const val TEAL = "123F3A"
    private const val BRASS = "C49A48"

    fun exportAsWordFile(context: Context, poem: PoemEntity): Uri {
        val outFile = exportFile(context, poem.title.ifBlank { "poema" })
        XWPFDocument().use { document ->
            configureBookPage(document)
            addPoemPage(document, poem, includePageBreak = false, titleSize = 26)
            write(document, outFile)
        }
        return fileUri(context, outFile)
    }

    fun exportMultiplePoemsAsWordFile(context: Context, poems: List<PoemEntity>): Uri {
        val outFile = exportFile(context, "poemas_seleccionados")
        XWPFDocument().use { document ->
            configureBookPage(document)
            poems.forEachIndexed { index, poem ->
                addPoemPage(document, poem, includePageBreak = index > 0, titleSize = 25)
            }
            addPageNumberHint(document)
            write(document, outFile)
        }
        return fileUri(context, outFile)
    }

    fun exportBookAsWordFile(context: Context, book: BookEntity, poems: List<PoemEntity>): Uri {
        val outFile = exportFile(context, book.title.ifBlank { "libro" })
        XWPFDocument().use { document ->
            configureBookPage(document)
            addCover(document, book, poems.size)
            poems.forEach { poem ->
                addPoemPage(document, poem, includePageBreak = true, titleSize = 24)
            }
            addPageNumberHint(document)
            write(document, outFile)
        }
        return fileUri(context, outFile)
    }

    fun wordMimeType(): String = MIME_DOCX

    private fun exportFile(context: Context, rawName: String): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = rawName
            .replace(Regex("[^A-Za-z0-9ÁÉÍÓÚÜÑáéíóúüñ_\\- ]"), "_")
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifBlank { "poema" }
        return File(exportDir, "$safeName.docx")
    }

    private fun fileUri(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    private fun write(document: XWPFDocument, file: File) {
        FileOutputStream(file).use { out -> document.write(out) }
    }

    private fun configureBookPage(document: XWPFDocument) {
        val sectPr = document.document.body.addNewSectPr()
        val pageSize = sectPr.addNewPgSz()
        pageSize.w = BigInteger.valueOf(11906)
        pageSize.h = BigInteger.valueOf(16838)
        val pageMar = sectPr.addNewPgMar()
        pageMar.left = BigInteger.valueOf(1440)
        pageMar.right = BigInteger.valueOf(1440)
        pageMar.top = BigInteger.valueOf(1440)
        pageMar.bottom = BigInteger.valueOf(1440)
        pageMar.header = BigInteger.valueOf(720)
        pageMar.footer = BigInteger.valueOf(720)
    }

    private fun addCover(document: XWPFDocument, book: BookEntity, poemCount: Int) {
        repeat(4) { document.createParagraph() }
        addCenteredText(document, book.title, 30, INK, bold = true)
        addRule(document)
        addCenteredText(document, book.author, 18, WINE, bold = false)
        addCenteredText(document, "$poemCount poemas", 12, TEAL, bold = true)
        if (book.description.isNotBlank()) {
            document.createParagraph().spacingAfter = 260
            val paragraph = document.createParagraph()
            paragraph.alignment = ParagraphAlignment.BOTH
            paragraph.indentationLeft = 720
            paragraph.indentationRight = 720
            paragraph.spacingBetween = 1.3
            val run = paragraph.createRun()
            run.fontFamily = FONT_SERIF
            run.fontSize = 14
            run.setColor(INK)
            run.setText(book.description)
        }
    }

    private fun addPoemPage(
        document: XWPFDocument,
        poem: PoemEntity,
        includePageBreak: Boolean,
        titleSize: Int
    ) {
        val titleParagraph = document.createParagraph()
        if (includePageBreak) titleParagraph.createRun().addBreak(BreakType.PAGE)
        titleParagraph.alignment = ParagraphAlignment.CENTER
        titleParagraph.spacingAfter = 180
        val titleRun = titleParagraph.createRun()
        titleRun.setText(poem.title.ifBlank { "Poema sin título" })
        titleRun.fontSize = titleSize
        titleRun.fontFamily = FONT_SERIF
        titleRun.isBold = true
        titleRun.setColor(INK)

        addRule(document)

        if (poem.epigraph.isNotBlank()) {
            val epigraph = document.createParagraph()
            epigraph.alignment = ParagraphAlignment.RIGHT
            epigraph.indentationLeft = 1200
            epigraph.spacingAfter = 320
            val run = epigraph.createRun()
            run.setText(poem.epigraph)
            run.fontSize = 13
            run.fontFamily = FONT_SERIF
            run.isItalic = true
            run.setColor(WINE)
        }

        poem.body.lines().forEach { line ->
            val paragraph = document.createParagraph()
            paragraph.alignment = ParagraphAlignment.CENTER
            paragraph.spacingBetween = 1.45
            paragraph.spacingAfter = if (line.isBlank()) 130 else 55
            val run = paragraph.createRun()
            run.fontFamily = FONT_SERIF
            run.fontSize = 14
            run.setColor(INK)
            run.setText(if (line.isBlank()) " " else line)
        }

        if (poem.signature.isNotBlank()) {
            val signature = document.createParagraph()
            signature.alignment = ParagraphAlignment.RIGHT
            signature.spacingBefore = 380
            val run = signature.createRun()
            run.setText(poem.signature)
            run.fontSize = 13
            run.fontFamily = FONT_SERIF
            run.isItalic = true
            run.setColor(TEAL)
        }
    }

    private fun addCenteredText(
        document: XWPFDocument,
        text: String,
        size: Int,
        color: String,
        bold: Boolean
    ): XWPFParagraph {
        val paragraph = document.createParagraph()
        paragraph.alignment = ParagraphAlignment.CENTER
        paragraph.spacingAfter = 220
        val run = paragraph.createRun()
        run.setText(text)
        run.fontFamily = FONT_SERIF
        run.fontSize = size
        run.isBold = bold
        run.setColor(color)
        return paragraph
    }

    private fun addRule(document: XWPFDocument) {
        val paragraph = document.createParagraph()
        paragraph.alignment = ParagraphAlignment.CENTER
        paragraph.spacingAfter = 280
        val run = paragraph.createRun()
        run.setText("________________")
        run.fontFamily = FONT_SERIF
        run.fontSize = 10
        run.setColor(BRASS)
        run.underline = UnderlinePatterns.NONE
    }

    private fun addPageNumberHint(document: XWPFDocument) {
        val paragraph = document.createParagraph()
        paragraph.alignment = ParagraphAlignment.CENTER
        paragraph.spacingBefore = 300
        val run = paragraph.createRun()
        run.setText("Documento Word generado por Biblioteca Poética")
        run.fontFamily = FONT_SERIF
        run.fontSize = 10
        run.setColor(TEAL)
    }
}
