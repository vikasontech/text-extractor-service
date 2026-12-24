package org.radheshyam.text_extractor_service.books

import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.text.PDFTextStripper
import org.apache.tika.Tika
import org.springframework.stereotype.Component

/**
 * PDFs are read page by page with PDFBox, so every chunk knows its page.
 * Other formats (EPUB, DOCX, TXT, ...) go through Tika and get page number 0 ("no page").
 */
@Component
class BookTextExtractor {

    // Tika's default stops at 100,000 characters, far too short for a book.
    private val tika = Tika().apply { maxStringLength = -1 }

    fun extract(bytes: ByteArray, fileName: String, contentType: String?): List<ExtractedPage> {
        val isPdf = contentType == "application/pdf" || fileName.endsWith(".pdf", ignoreCase = true)
        val pages = if (isPdf) extractPdf(bytes)
                    else listOf(ExtractedPage(0, tika.parseToString(bytes.inputStream())))
        return pages
            .map { it.copy(text = clean(it.text)) }
            .filter { it.text.isNotBlank() }
    }

    // PDFBox 2.x API (your pom has 2.0.30). With PDFBox 3.x use Loader.loadPDF(bytes).
    private fun extractPdf(bytes: ByteArray): List<ExtractedPage> =
        PDDocument.load(bytes).use { pdf ->
            val stripper = PDFTextStripper().apply { sortByPosition = true }
            (1..pdf.numberOfPages).map { p ->
                stripper.startPage = p
                stripper.endPage = p
                ExtractedPage(p, stripper.getText(pdf))
            }
        }

    private fun clean(s: String): String =
        s.replace("\u0000", "")                    // Postgres text columns reject NUL characters
            .replace(Regex("[ \\t]+\\n"), "\n")    // trailing spaces
            .replace(Regex("\\n{3,}"), "\n\n")     // runs of blank lines
            .trim()
}
