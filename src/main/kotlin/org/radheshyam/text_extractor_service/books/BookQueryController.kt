package org.radheshyam.text_extractor_service.books

import io.swagger.v3.oas.annotations.tags.Tag
import org.radheshyam.text_extractor_service.infrastructure.security.CurrentUserProvider
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor
import org.springframework.ai.document.Document
import org.springframework.ai.session.advisor.SessionAdvisors
import org.springframework.ai.vectorstore.SearchRequest
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import org.springframework.web.server.ResponseStatusException
import java.util.UUID
// CurrentUserProvider: your existing class; SessionAdvisors: from the Spring AI session module.

/**
 * Ask questions about one book.
 *
 *   POST /api/books/{bookId}/ask
 *   { "question": "What does the author say about habits?", "conversationId": "optional" }
 *
 * Returns the answer, the conversationId to send with follow-up questions,
 * and the passages used, with page numbers.
 */
@RestController
@RequestMapping("/api/v1/books/{bookId}")
@Tag(name="books")
class BookQueryController(
    @Qualifier("bookChatClient") private val chatClient: ChatClient,
    private val bookVectors: BookVectorStore,
    private val books: BookRepository,
    private val currentUser: CurrentUserProvider
) {
    private val f = FilterExpressionBuilder()
    private val conversationIdPattern = Regex("[A-Za-z0-9_-]{1,64}")

    @PostMapping("/ask")
    fun ask(@PathVariable bookId: UUID, @RequestBody req: BookAskRequest): BookAnswer {
        val user = currentUser.get()

        val book = books.find(bookId, user.id)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
        if (book.status != "READY")
            throw ResponseStatusException(HttpStatus.CONFLICT, "Book is ${book.status}, not READY yet")

        val question = req.question.trim()
        if (question.isEmpty() || question.length > MAX_QUESTION_CHARS)
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Question must be 1-$MAX_QUESTION_CHARS characters")

        // The conversation is scoped to this user and this book on the server,
        // so a client can never open someone else's conversation by guessing an ID.
        val conversationId = req.conversationId?.takeIf { conversationIdPattern.matches(it) }
            ?: UUID.randomUUID().toString()
        val sessionId = UUID.nameUUIDFromBytes("book:$bookId:${user.id}:$conversationId".toByteArray()).toString()

        // Search only this user's chunks of this book.
        val filter = f.and(
            f.eq("owner", user.id),
            f.eq("bookId", bookId.toString())
        ).build()

        val qaAdvisor = QuestionAnswerAdvisor.builder(bookVectors.store)
            .searchRequest(
                SearchRequest.builder()
                    .filterExpression(filter)
                    .topK(TOP_K)
                    .similarityThreshold(SIMILARITY_THRESHOLD)
                    .build()
            )
            .promptTemplate(BookAiConfig.BOOK_RAG_TEMPLATE)
            .build()

        val response = chatClient.prompt()
            .user(question)
            .advisors(SessionAdvisors.session(sessionId))
            .advisors(qaAdvisor)
            .call()
            .chatClientResponse()

        val answer = response.chatResponse()?.result?.output?.text.orEmpty()

        @Suppress("UNCHECKED_CAST")
        val docs = response.context()[QuestionAnswerAdvisor.RETRIEVED_DOCUMENTS] as? List<Document>
            ?: emptyList()

        val sources =
            if (answer.contains(BookAiConfig.NOT_FOUND_PHRASE, ignoreCase = true)) emptyList()
            else docs
                .sortedWith(compareBy(nullsLast()) { (it.metadata["chunk"] as? Number)?.toInt() })
                .map { d ->
                    BookSource(
                        page = (d.metadata["page"] as? Number)?.toInt(),
                        chunk = (d.metadata["chunk"] as? Number)?.toInt(),
                        score = d.score,
                        snippet = d.text.orEmpty().substringAfter('\n').take(200)   // drop the [title, p. N] label
                    )
                }

        return BookAnswer(bookId, conversationId, answer, sources)
    }

    companion object {
        const val TOP_K = 6
        const val SIMILARITY_THRESHOLD = 0.4     // tune by logging scores on real questions
        const val MAX_QUESTION_CHARS = 2000
    }
}
