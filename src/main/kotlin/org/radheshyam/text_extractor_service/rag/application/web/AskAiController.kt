package org.radheshyam.text_extractor_service.rag.application.web

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.tags.Tag
import org.radheshyam.text_extractor_service.rag.domain.service.RagService
import org.radheshyam.text_extractor_service.rag.domain.vo.RagAnswer
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/ask")
@Tag(name = "Ask AI")
class AskAiController(
    private val ragService: RagService,
) {
    @Operation(
        summary = "",
        description = ""
    )
    @GetMapping()
    fun askAiRag(
        @Parameter(
            description = "Search details query string",
            required = true,
            content = [Content(mediaType = MediaType.APPLICATION_JSON_VALUE)]
        )
        @RequestParam("query") query: String,
        @RequestParam("source") source: String?=null,
        @RequestParam("conversationId") cid: String?=null
    ): ResponseEntity<RagAnswer> {
        val ragAnswer = ragService.askAi(query, cid, source)
        return ResponseEntity.ok(ragAnswer);
    }
}