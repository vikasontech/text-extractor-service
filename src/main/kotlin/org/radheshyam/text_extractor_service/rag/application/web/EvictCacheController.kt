package org.radheshyam.text_extractor_service.rag.application.web

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.tags.Tag
import org.radheshyam.text_extractor_service.infrastructure.security.CurrentUserProvider
import org.radheshyam.text_extractor_service.rag.domain.service.RagService
import org.radheshyam.text_extractor_service.rag.domain.service.SemanticCache
import org.radheshyam.text_extractor_service.rag.domain.vo.RagAnswer
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/caches")
@Tag(name = "Cache")
class EvictCacheController(
    private val currentUserProvider: CurrentUserProvider,
    private val semanticCache: SemanticCache,
) {
    @Operation(
        summary = "",
        description = ""
    )
    @DeleteMapping()
    fun evictCache(
//        @Parameter(
//            description = "Search details query string",
//            required = true,
//            content = [Content(mediaType = MediaType.APPLICATION_JSON_VALUE)]
//        )
//        @RequestParam("userId") query: String,
    ): ResponseEntity<RagAnswer> {
        val id = currentUserProvider.get().id
        semanticCache.evictUser(id)
        return ResponseEntity.ok().build();
    }
}