package org.radheshyam.text_extractor_service.infrastructure.ai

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
import org.springframework.context.annotation.Bean
import org.springframework.core.io.ClassPathResource
import org.springframework.stereotype.Component

@Component
class AiChatClientConfig {
    constructor()

    @Bean("ragChatClient")
    fun ragChatClient(
        chatClientBuilder: ChatClient.Builder,
        vectorStore: VectorStore,
        sessionService: SessionService,
    ): ChatClient {
        val ragTemplate = PromptTemplate(
            """
            Context passages:
            ---------------------
            {question_answer_context}
            ---------------------

            Question: {query}
        """.trimIndent()
        )
        val build: QuestionAnswerAdvisor = QuestionAnswerAdvisor.builder(vectorStore)
            .searchRequest(
                SearchRequest.builder()
                    .topK(5)
                    .similarityThreshold(0.5).build()
            )
            .promptTemplate(ragTemplate).build()

        val build1= SessionAdvisors.builder(sessionService)
            .compaction(TurnCountTrigger(20), WindowCompactionStrategy.builder().lastTurns(10).build())
            .build().toMutableList()

        build1.add(build)

        return chatClientBuilder
            .defaultSystem(ClassPathResource("static/prompts/rag-system.st"))
            .defaultAdvisors(build1).build()
    }
}