package org.radheshyam.text_extractor_service.books

import java.time.Instant
import java.util.UUID

/** What the API returns for a book. */
data class BookView(
    val id: UUID,
    val title: String,
    val fileName: String,
    val status: String,          // UPLOADED, PROCESSING, READY, FAILED
    val pageCount: Int?,
    val chunkCount: Int?,
    val sizeBytes: Long,
    val error: String?,
    val createdAt: Instant
)

data class PagedResult<T>(
    val content: List<T>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int
) {
    companion object {
        fun <T> of(content: List<T>, page: Int, size: Int, total: Long) =
            PagedResult(content, page, size, total, ((total + size - 1) / size).toInt())
    }
}

/** One page of extracted text. number = 0 means the format has no pages. */
data class ExtractedPage(val number: Int, val text: String)

/** A book claimed by the background processor. */
data class BookJob(
    val id: UUID,
    val ownerId: String,
    val title: String,
    val fileName: String,
    val contentType: String?
)

data class BookPageText(val bookId: UUID, val page: Int, val text: String)

data class BookAskRequest(
    val question: String,
    val conversationId: String? = null   // omit to start a new conversation
)

data class BookSource(
    val page: Int?,
    val chunk: Int?,
    val score: Double?,
    val snippet: String
)

data class BookAnswer(
    val bookId: UUID,
    val conversationId: String,
    val answer: String,
    val sources: List<BookSource>
)
