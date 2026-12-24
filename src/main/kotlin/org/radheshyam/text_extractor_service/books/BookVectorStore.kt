package org.radheshyam.text_extractor_service.books

import org.springframework.ai.embedding.EmbeddingModel
import org.springframework.ai.vectorstore.pgvector.PgVectorStore
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component

/**
 * Book chunks live in their own table, book_vector_store, separate from your existing vector_store.
 * That way a 1,000-chunk book never crowds out your other documents in the existing RAG,
 * and the existing RAG code needs no changes.
 *
 * Deliberately NOT a @Bean of type VectorStore: a second VectorStore bean would stop
 * Spring AI from auto-configuring your main one.
 */
@Component
class BookVectorStore(jdbcTemplate: JdbcTemplate, embeddingModel: EmbeddingModel) {

    val store: PgVectorStore = PgVectorStore.builder(jdbcTemplate, embeddingModel)
        .vectorTableName("book_vector_store")
        .dimensions(768)                                    // nomic-embed-text
        .distanceType(PgVectorStore.PgDistanceType.COSINE_DISTANCE)
        .indexType(PgVectorStore.PgIndexType.HNSW)
        .initializeSchema(true)
        .build()
        .also { it.afterPropertiesSet() }                   // creates the table, since it isn't a managed bean
}
