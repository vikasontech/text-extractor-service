package org.radheshyam.text_extractor_service.extractor.domain.model.entity

import org.radheshyam.text_extractor_service.extractor.domain.model.value_object.FileIdVO
import org.slf4j.LoggerFactory
import org.springframework.http.MediaType
import org.springframework.web.multipart.MultipartFile
import java.io.File
import java.nio.file.Files
import java.util.function.Function

class UploadedFileEntity {
    private val fileId: FileIdVO
    private var tempFile: File? = null
    private val multipartFile: MultipartFile
    private val log= LoggerFactory.getLogger(this::class.java)

    constructor(multipartFile: MultipartFile) {
        this.multipartFile = multipartFile
        fileId = FileIdVO.generateId()
        // validate the multipartFile
        validateFile(MediaType.APPLICATION_PDF)
    }

    private val fileNameProvider = Function { it: String -> "uploaded-$it" }
    fun tempFileTransfer() {
        log.info("tempFileTransfer called")
        val createTempDirectory =
            Files.createTempDirectory("temp")
        this.tempFile = Files.createTempFile(createTempDirectory,fileNameProvider.apply(fileId.getId()), ".pdf")
            .toFile()?: throw IllegalStateException("Cannot create temp file")
        multipartFile.transferTo(this.tempFile!!)
        println("Successfully transfer temp file")
    }

    fun getTempFile(): File {
        if (tempFile == null) {
            tempFileTransfer()
        }
        return tempFile!!
    }

    fun deleteTempFile(){
        log.info("deleteTempFile called")
        log.debug("delete temp file: ${tempFile?.absolutePath}")
        if(!Files.deleteIfExists(tempFile!!.toPath()))
            throw IllegalStateException("Cannot delete temp file: $tempFile")
    }

    private fun validateFile(mediaType: MediaType?= MediaType.APPLICATION_PDF) {
        // 1. Check if empty
        if (multipartFile.isEmpty) {
            throw IllegalArgumentException("File is empty.")
        }

        // 2. Validate MIME type
        // The 'application/pdf' check is the standard for PDF files
        val contentType = multipartFile.contentType

        if (contentType != mediaType.toString()) {
            throw IllegalArgumentException("Only ${mediaType?.type?:mediaType.toString()} files are supported. Received: $contentType")
        }

        // 3. Validate Extension
        val fileName = multipartFile.originalFilename
        if (fileName == null
            || !(fileName.endsWith(".pdf", ignoreCase = true)
            || fileName.endsWith(".md", ignoreCase = true))
            ) {
            throw IllegalArgumentException("Invalid multipartFile extension. Please use .pdf, .md")
        }
    }
}