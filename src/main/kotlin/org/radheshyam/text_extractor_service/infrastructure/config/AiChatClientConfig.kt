package org.radheshyam.text_extractor_service.infrastructure.config

import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor
import org.springframework.ai.chat.prompt.PromptTemplate
import org.springframework.ai.vectorstore.SearchRequest
import org.springframework.ai.vectorstore.VectorStore
import org.springframework.context.annotation.Bean
import org.springframework.core.io.ClassPathResource
import org.springframework.stereotype.Component


@Component
class AiChatClientConfig {
    constructor()

    @Bean("RagChatClient")
    fun ragChatClient(
        chatClientBuilder: ChatClient.Builder,
        vectorStore: VectorStore
    ): ChatClient {
        val ragTemplate = PromptTemplate("""
            Context passages:
            ---------------------
            {question_answer_context}
            ---------------------

            Question: {query}
        """.trimIndent())

        return chatClientBuilder
            .defaultSystem(ClassPathResource("static/prompts/rag-system.st"))
            .defaultAdvisors(
                QuestionAnswerAdvisor.builder(vectorStore)
                    .searchRequest(
                        SearchRequest.builder()
                            .topK(5)
                            .similarityThreshold(0.5).build()
                    )
                    .promptTemplate( ragTemplate ).build()
            ).build()
    }
}