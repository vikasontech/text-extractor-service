package org.radheshyam.text_extractor_service.documents.application.web

import io.swagger.v3.oas.annotations.tags.Tag
import org.radheshyam.text_extractor_service.infrastructure.security.CurrentUserProvider
import org.radheshyam.text_extractor_service.rag.domain.service.SemanticCache
import org.springframework.ai.vectorstore.VectorStore
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder
import org.springframework.http.ResponseEntity
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/documents")
@Tag(name = "Documents")
class DeleteDocumentsController(
    private val vectorStore: VectorStore,
    private val jdbcTemplate: JdbcTemplate,
    private val semanticCache: SemanticCache,
    private val currentUser: CurrentUserProvider
) {
    private val b = FilterExpressionBuilder()

    @DeleteMapping
    fun delete(@RequestParam source: String): ResponseEntity<Void> {
        val userId = currentUser.get().id

        val count = jdbcTemplate.queryForObject(
            """SELECT count(*) FROM vector_store
               WHERE metadata->>'owner' = ? AND metadata->>'source' = ?""",
            Int::class.java, userId, source
        ) ?: 0
        if (count == 0) return ResponseEntity.notFound().build()

        vectorStore.delete(
            b.and(b.eq("owner", userId), b.eq("source", source)).build()
        )
        semanticCache.evictUser(userId)

        return ResponseEntity.noContent().build()
    }
}