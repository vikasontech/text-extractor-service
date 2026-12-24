package org.radheshyam.text_extractor_service.infrastructure.document.impl

import org.apache.pdfbox.pdmodel.PDDocument
import org.radheshyam.text_extractor_service.documents.domain.model.entity.UploadedFileEntity
import org.radheshyam.text_extractor_service.infrastructure.document.TabulaTextExtractorService
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import technology.tabula.ObjectExtractor
import technology.tabula.Page
import technology.tabula.RectangularTextContainer
import technology.tabula.Table
import technology.tabula.extractors.BasicExtractionAlgorithm
import technology.tabula.extractors.SpreadsheetExtractionAlgorithm
import java.io.File
import java.util.stream.Collectors


@Component
class TabulaTextExtractorServiceImpl : TabulaTextExtractorService {
    private val log = LoggerFactory.getLogger(TabulaTextExtractorServiceImpl::class.java)
    override fun extractor(file: File): String {
        val document: PDDocument? = PDDocument.load(file)
        val extractor = ObjectExtractor(document)


        val pages = extractor.extract()
        val values = mutableListOf<String>();
        while (pages.hasNext()) {
            val page = pages.next()
            val tables = getTables(page)
            val collect = tables.stream()
                .flatMap { convertToJson(it).stream() }
                .collect(Collectors.toList())

            values.addAll(collect)
        }
        println(values)
        return values.joinToString("\n");
    }

    private fun getTables(
        page: Page
    ): List<Table> {
        val sea = SpreadsheetExtractionAlgorithm()
        if (sea.isTabular(page)) {
            return sea.extract(page)
        } else {
            val bea =
                BasicExtractionAlgorithm()
            return bea.extract(page)
        }
    }

    private fun convertToJson(table: Table): MutableList<String> {
        val rows: MutableList<MutableList<RectangularTextContainer<*>?>> = table.rows

        val values = mutableListOf<String?>()
        for (row in rows) {
            for (cell in row) {
                values.add(cell!!.text)
            }
            println(values)
        }
        @Suppress("UNCHECKED_CAST")
        return values as MutableList<String>
    }

    override fun extractor(uploadedFileEntity: UploadedFileEntity): String {
        log.info(uploadedFileEntity.toString())
        println(1)
        return "Tabula result"
    }
}