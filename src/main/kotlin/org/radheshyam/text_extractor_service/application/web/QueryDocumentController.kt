package org.radheshyam.text_extractor_service.application.web

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import org.radheshyam.text_extractor_service.application.service.UploadFileService
import org.radheshyam.text_extractor_service.vectordb.DocumentRetrievalService
import org.slf4j.LoggerFactory
import org.springframework.http.MediaType

@RestController
@RequestMapping("/api/v1/vectors")
class QueryDocumentController(
    private val documentRetrievalService: DocumentRetrievalService
) {

    @Operation(
        summary = "",
        description = ""
    )
    @GetMapping("/query" )
    fun uploadPdf(
        @Parameter(
            description = "Search details query string",
            required = true,
            content = [Content(mediaType = MediaType.APPLICATION_JSON_VALUE)]
        ) @RequestParam("query") query: String
    ): ResponseEntity<String> {

        val message = documentRetrievalService.findSimilarDocuments(query)
        println(message)
        return ResponseEntity.ok(message.toString());
    }

    companion object {
        private val log = LoggerFactory.getLogger(QueryDocumentController::class.java)
    }
}

