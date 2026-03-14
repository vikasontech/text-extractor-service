package org.radheshyam.text_extractor_service.domain.model.entity

import org.springframework.web.multipart.MultipartFile

class UploadedFileEntity {
    //    private lateinit var  multipartFile: File
//    private val fileId: FileIdVO
//    private var tempFile: File? = null
    private val multipartFile: MultipartFile

    constructor(multipartFile: MultipartFile) {
        this.multipartFile = multipartFile
        // validate the multipartFile
        validateFIle()
    }

    private fun validateFIle() {
        // 1. Check if empty
        if (multipartFile.isEmpty) {
            throw IllegalArgumentException("File is empty.")
        }

        // 2. Validate MIME type
        // The 'application/pdf' check is the standard for PDF files
        val contentType = multipartFile.contentType
        if (contentType != "application/pdf") {
            throw IllegalArgumentException("Only PDF files are supported. Received: $contentType")
        }

        // 3. Validate Extension
        val fileName = multipartFile.originalFilename
        if (fileName == null || !fileName.endsWith(".pdf", ignoreCase = true)) {
            throw IllegalArgumentException("Invalid multipartFile extension. Please use .pdf")
        }
    }
}