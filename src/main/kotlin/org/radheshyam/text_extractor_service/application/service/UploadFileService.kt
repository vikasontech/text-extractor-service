package org.radheshyam.text_extractor_service.application.service

import org.springframework.web.multipart.MultipartFile

interface UploadFileService {
    fun extractTexts(multipartFile: MultipartFile)
}
