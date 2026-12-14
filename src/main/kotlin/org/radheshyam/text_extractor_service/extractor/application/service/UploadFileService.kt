package org.radheshyam.text_extractor_service.extractor.application.service

import org.springframework.web.multipart.MultipartFile

interface UploadFileService {
    fun extractTextsFromPdf(multipartFile: MultipartFile)
    fun extractTextsFromMdFile(file: MultipartFile)
}
