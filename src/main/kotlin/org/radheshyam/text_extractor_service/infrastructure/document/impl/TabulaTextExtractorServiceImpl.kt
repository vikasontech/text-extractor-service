package org.radheshyam.text_extractor_service.infrastructure.document.impl

import org.radheshyam.text_extractor_service.domain.model.entity.UploadedFileEntity
import org.radheshyam.text_extractor_service.infrastructure.document.TabulaTextExtractorService
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.io.File

@Component
class TabulaTextExtractorServiceImpl : TabulaTextExtractorService {
    private val log = LoggerFactory.getLogger(TabulaTextExtractorServiceImpl::class.java)
    override fun extractor(file: File): String {
        println(1)
        return ""
    }
    override fun extractor(uploadedFileEntity: UploadedFileEntity): String {
        log.info(uploadedFileEntity.toString())
        println(1)
        return "Tabula result"
    }
}