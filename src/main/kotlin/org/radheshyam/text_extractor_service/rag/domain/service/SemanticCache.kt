package org.radheshyam.text_extractor_service.rag.domain.service
import org.radheshyam.text_extractor_service.rag.domain.vo.RagAnswer
import org.springframework.ai.document.Document
import org.springframework.ai.embedding.EmbeddingModel
import org.springframework.ai.vectorstore.SearchRequest
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder
import org.springframework.ai.vectorstore.pgvector.PgVectorStore
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component
import tools.jackson.databind.json.JsonMapper
import java.time.Duration

@Component
class SemanticCache(
    jdbcTemplate: JdbcTemplate,
    embeddingModel: EmbeddingModel,
    private val json: JsonMapper
) {
    private val threshold = 0.93
    private val ttl = Duration.ofDays(1)
    private val b = FilterExpressionBuilder()

    // Not a @Bean on purpose: a second VectorStore bean would stop Spring AI
    // from auto-configuring your main one.
    private val store = PgVectorStore.builder(jdbcTemplate, embeddingModel)
        .vectorTableName("semantic_cache")
        .dimensions(768)
        .distanceType(PgVectorStore.PgDistanceType.COSINE_DISTANCE)
        .indexType(PgVectorStore.PgIndexType.HNSW)
        .initializeSchema(true)
        .build()
        .also { it.afterPropertiesSet() }   // creates the table, since it's not a managed bean

    fun lookup(question: String, userId: String): RagAnswer? {
        val hit = store.similaritySearch(
            SearchRequest.builder()
                .query(question)
                .topK(1)
                .similarityThreshold(threshold)
                .filterExpression(b.eq("owner", userId).build())
                .build()
        ).firstOrNull() ?: return null

        val createdAt = (hit.metadata["createdAt"] as? Number)?.toLong() ?: return null
        if (System.currentTimeMillis() - createdAt > ttl.toMillis()) return null
        if (numbersIn(question) != numbersIn(hit.text ?: "")) return null   // see "the big caveat"

        return json.readValue(hit.metadata["answer"] as String, RagAnswer::class.java)
    }

    fun put(question: String, userId: String, answer: RagAnswer) {
        store.add(listOf(
            Document.builder()
                .text(question)
                .metadata(mapOf(
                    "owner" to userId,
                    "answer" to json.writeValueAsString(answer),
                    "createdAt" to System.currentTimeMillis()
                ))
                .build()
        ))
    }

    fun evictUser(userId: String) = store.delete(b.eq("owner", userId).build())

    private fun numbersIn(s: String) = Regex("\\d+").findAll(s).map { it.value }.toSet()
}