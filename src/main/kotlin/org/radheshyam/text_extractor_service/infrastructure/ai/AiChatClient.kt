//package org.radheshyam.text_extractor_service.infrastructure.ai
//
//import org.springframework.ai.chat.client.ChatClient
//import org.springframework.beans.factory.annotation.Qualifier
//import org.springframework.stereotype.Component
//
//interface AiChatClient {
//    fun generations(query: String): String?
//}
//@Component
//class DefaultAiChatClient(
//    @Qualifier("OllamaChatClient")
//    private val ollamaChatClient: ChatClient
//): AiChatClient {
//
//    override fun generations(query: String): String? {
//        return ollamaChatClient.prompt()
//            .user(query)
//            .call()
//            .content();
//    }
//}