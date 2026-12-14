package org.radheshyam.text_extractor_service.infrastructure.document

import org.radheshyam.text_extractor_service.extractor.domain.model.entity.UploadedFileEntity
import java.io.File

interface  TextExtractorService {
    fun extractor(uploadedFileEntity: UploadedFileEntity): String

    fun extractor(file: File): String
}