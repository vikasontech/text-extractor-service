package org.radheshyam.text_extractor_service.infrastructure.ai

import org.apache.commons.math3.linear.OpenMapRealVector
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.client.advisor.api.Advisor
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor
import org.springframework.ai.chat.prompt.PromptTemplate
import org.springframework.ai.session.SessionService
import org.springframework.ai.session.advisor.SessionAdvisors
import org.springframework.ai.session.compaction.TurnCountTrigger
import org.springframework.ai.session.compaction.WindowCompactionStrategy
import org.springframework.ai.vectorstore.SearchRequest
import org.springframework.ai.vectorstore.VectorStore
import org.springframework.ai.vectorstore.filter.Filter
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder
import org.springframework.context.annotation.Bean
import org.springframework.core.io.ClassPathResource
import org.springframework.stereotype.Component


@Component
class AiChatClientConfigV2(
    private val sessionService: SessionService,
    private val vectorStore: VectorStore,
    private val chatClientBuilder: ChatClient.Builder,
) {

    fun ragChatClientV2(exp: Filter.Expression): ChatClient {
        val ragTemplate = PromptTemplate(
            """
            Context passages:
            ---------------------
            {question_answer_context}
            ---------------------

            Question: {query}
        """.trimIndent()
        )

        val advisors = SessionAdvisors.builder(sessionService)
            .compaction(TurnCountTrigger(20), WindowCompactionStrategy.builder().lastTurns(10).build())
            .build().toMutableList()

        val qaAdvisor: QuestionAnswerAdvisor = QuestionAnswerAdvisor.builder(vectorStore)
            .searchRequest(
                SearchRequest.builder()
                    .filterExpression(exp)
                    .topK(5)
                    .similarityThreshold(0.5).build()
            )
            .promptTemplate(ragTemplate).build()

        advisors.add(qaAdvisor)
        return chatClientBuilder
            .defaultSystem(ClassPathResource("static/prompts/rag-system.st"))
            .defaultAdvisors(advisors).build()

    }
}