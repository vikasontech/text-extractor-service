package org.radheshyam.text_extractor_service.infrastructure.document

import org.radheshyam.text_extractor_service.domain.model.entity.UploadedFileEntity

interface  TextExtractorService {
    fun extractor(uploadedFileEntity: UploadedFileEntity): String
}