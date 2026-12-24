package org.radheshyam.text_extractor_service.rag.domain.service

import org.radheshyam.text_extractor_service.infrastructure.ai.AiChatClientConfigV2
import org.radheshyam.text_extractor_service.infrastructure.security.CurrentUserProvider
import org.radheshyam.text_extractor_service.rag.domain.vo.RagAnswer
import org.radheshyam.text_extractor_service.rag.domain.vo.SourceRef
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.client.advisor.api.MemoryAdvisor
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor
import org.springframework.ai.document.Document
import org.springframework.ai.session.SessionRepository
import org.springframework.ai.session.SessionService
import org.springframework.ai.session.advisor.SessionAdvisors
import org.springframework.ai.session.compaction.TurnCountTrigger
import org.springframework.ai.session.compaction.WindowCompactionStrategy
import org.springframework.ai.vectorstore.SearchRequest
import org.springframework.ai.vectorstore.VectorStore
import org.springframework.ai.vectorstore.filter.Filter
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Component
import java.util.UUID


interface RagService {
    fun askAi(query: String, cid: String?, source: String? = null): RagAnswer
}
@Component
class DefaultRagService(
    private val aiChatClientConfigV2: AiChatClientConfigV2,
    private val sessionService: SessionService,
    private val semanticCache: SemanticCache,
    private val currentUserProvider: CurrentUserProvider,
) : RagService {

    override fun askAi(query: String, cid: String?, source: String?): RagAnswer {
        val conversationId = getConversationId(cid)
        val firstRun = sessionService.getActiveMessages(conversationId).isEmpty()
        val userId= currentUserProvider.get().id
        if (firstRun) {
            semanticCache.lookup(query, userId)?.let { cached ->
                // keep the conversation consistent: record this Q&A in the session too
                // (check appendMessage's exact signature in your version)
                return cached.copy(cached = true)
            }
        }
        val b = FilterExpressionBuilder()
//        val source: String? = "merchant-domain-context.md"
        var op = b.eq("owner", userId)
        if (source != null) {
            op = b.and(op, b.eq("source", source))
        }
        val exp = op.build()

        val response = aiChatClientConfigV2.ragChatClientV2(exp)
            .prompt()
            .advisors{ SessionAdvisors.session(conversationId)}
            .advisors { a -> a.params(mutableMapOf<String, Any>(MemoryAdvisor.CONVERSATION_ID to conversationId)) }
            .user(query)
            .call()
            .chatClientResponse()

        @Suppress("UNCHECKED_CAST")
        val docs = response.context()[QuestionAnswerAdvisor.RETRIEVED_DOCUMENTS]
                as? List<Document> ?: emptyList()


        val answer =  RagAnswer(
            answer = response.chatResponse()?.result?.output?.text,
            sources = docs.map {
                SourceRef(
                    source = it.metadata["source"] as? String,
                    snippet = it.text?.take(200)
                )
            },
            conversationId = conversationId,
        )
        if (firstRun) semanticCache.put(query, userId, answer)

        return answer
    }
    private fun getConversationId(cid: String?): String {
        if (cid == null) {
            return UUID.randomUUID().toString()
        }
        return cid!!
    }
}

