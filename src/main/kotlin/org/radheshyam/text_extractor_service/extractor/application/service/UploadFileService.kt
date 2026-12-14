package org.radheshyam.text_extractor_service.extractor.application.service

import org.springframework.web.multipart.MultipartFile

interface UploadFileService {
    fun extractTexts(multipartFile: MultipartFile)
}
