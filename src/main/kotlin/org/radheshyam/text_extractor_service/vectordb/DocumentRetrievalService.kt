package org.radheshyam.text_extractor_service.vectordb

import org.springframework.ai.document.Document
import org.springframework.ai.vectorstore.SearchRequest
import org.springframework.ai.vectorstore.VectorStoreRetriever
import org.springframework.stereotype.Component

interface  DocumentRetrievalService {
    fun findSimilarDocuments(query: String): MutableList<Document>
}

@Component
class DocumentRetrievalServiceImpl(
    private val vectorStoreRetriever: VectorStoreRetriever,
): DocumentRetrievalService {

    override fun findSimilarDocuments(query: String): MutableList<Document> {
        val build = SearchRequest.builder()
            .query(query)
            .topK(5).build()
        return vectorStoreRetriever.similaritySearch(build)
    }

//    fun findSimilarDocumentsWithFilters(query: String, country: String?): MutableList<Document?> {
//        val request = SearchRequest.builder()
//            .query(query)
//            .topK(5)
//            .filterExpression("country == '$country'")
//            .build()
//
//        return retriever.similaritySearch(request)
//    }

}