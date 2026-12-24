package org.radheshyam.text_extractor_service.documents.application.web

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.tags.Tag
import org.radheshyam.text_extractor_service.documents.application.service.UploadFileService
import org.slf4j.LoggerFactory
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestPart
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile

@RestController
@RequestMapping("/api/v1/documents/upload")
@Tag(name = "Documents")
class UploadMdFileController(
    private val uploadFileService: UploadFileService
) {

    @Operation(
        summary = "Upload a MD file",
        description = "This endpoint accepts only PDF files. Maximum size is 10MB."
    )
    @PostMapping(value= ["/md"],  consumes = [MediaType.MULTIPART_FORM_DATA_VALUE] // Crucial for Swagger file picker
    )

    fun uploadMdFile(
        @Parameter(
            description = "The MD file to upload",
            required = true,
            content = [Content(mediaType = MediaType.MULTIPART_FORM_DATA_VALUE)]
        ) @RequestPart("file") file: MultipartFile
    ): ResponseEntity<String> {

         uploadFileService.extractTextsFromMdFile(file)

        return ResponseEntity.ok("Successfully uploaded");
    }

    companion object {
        private val log = LoggerFactory.getLogger(UploadMdFileController::class.java)
    }
}

