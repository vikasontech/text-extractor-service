package org.radheshyam.text_extractor_service.rag.domain.vo

data class RagAnswer(
    val answer: String?,
    val sources: List<SourceRef>,
    val conversationId: String,
    val cached: Boolean?=false
)