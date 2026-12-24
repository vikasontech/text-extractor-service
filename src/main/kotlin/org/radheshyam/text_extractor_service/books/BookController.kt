package org.radheshyam.text_extractor_service.books

import io.swagger.v3.oas.annotations.tags.Tag
import org.radheshyam.text_extractor_service.infrastructure.security.CurrentUserProvider
import org.springframework.ai.vectorstore.SearchRequest
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile
import org.springframework.web.server.ResponseStatusException
import java.security.MessageDigest
import java.util.UUID

/**
 * Upload and manage books.
 *
 *   POST   /api/books                     upload (multipart "file", optional "title") -> 202 + status UPLOADED
 *   GET    /api/books?page=0&size=20      list your books, newest first
 *   GET    /api/books/{id}                one book's status
 *   GET    /api/books/{id}/pages/{page}   extracted text of one page
 *   POST   /api/books/{id}/reprocess      extract + embed again from the stored file
 *   DELETE /api/books/{id}                delete book, file, pages and chunks
 */
@RestController
@RequestMapping("/api/v1/books")
@Tag(name="books")
class BookController(
    private val books: BookRepository,
    private val bookVectors: BookVectorStore,
    private val currentUser: CurrentUserProvider
) {
    private val f = FilterExpressionBuilder()

    @PostMapping(consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    fun upload(
        @RequestParam file: MultipartFile,
        @RequestParam(required = false) title: String?
    ): ResponseEntity<BookView> {
        if (file.isEmpty) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Empty file")
        val owner = currentUser.get().id
        val bytes = file.bytes
        val sha = sha256(bytes)

        // Same file uploaded before by this user: return the existing book, not a duplicate.
        books.findIdByHash(owner, sha)?.let { existing ->
            return ResponseEntity.ok(books.find(existing, owner)!!)
        }

        val fileName = (file.originalFilename ?: "book")
            .substringAfterLast('/').substringAfterLast('\\')
        val bookTitle = title?.trim()?.ifBlank { null } ?: fileName.substringBeforeLast('.')

        val id = books.create(owner, bookTitle, fileName, file.contentType, bytes, sha)
        return ResponseEntity.accepted().body(books.find(id, owner)!!)
    }

    @GetMapping
    fun list(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int
    ): PagedResult<BookView> =
        books.list(currentUser.get().id, page.coerceAtLeast(0), size.coerceIn(1, 100))

    @GetMapping("/{id}")
    fun get(@PathVariable id: UUID): BookView =
        books.find(id, currentUser.get().id) ?: throw notFound()

    @GetMapping("/{id}/pages/{page}")
    fun page(@PathVariable id: UUID, @PathVariable page: Int): BookPageText =
        books.findPage(id, currentUser.get().id, page) ?: throw notFound()

    @PostMapping("/{id}/reprocess")
    fun reprocess(@PathVariable id: UUID): BookView {
        val owner = currentUser.get().id
        if (!books.requeue(id, owner)) {
            // Either not this user's book, or it's still UPLOADED/PROCESSING
            books.find(id, owner) ?: throw notFound()
            throw ResponseStatusException(HttpStatus.CONFLICT, "Book is already queued or processing")
        }
        return books.find(id, owner)!!
    }

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: UUID): ResponseEntity<Void> {
        val owner = currentUser.get().id
        if (!books.delete(id, owner)) throw notFound()
        bookVectors.store.delete(
            f.and(f.eq("owner", owner), f.eq("bookId", id.toString())).build()
        )
        return ResponseEntity.noContent().build()
    }
    @GetMapping("/debug-search/")
    fun debugSearch(@RequestParam bookId: UUID, @RequestParam q: String): List<Map<String, Any?>> {
        val user = currentUser.get()
        val filter = f.and(f.eq("owner", user.id), f.eq("bookId", bookId.toString())).build()
        return bookVectors.store.similaritySearch(
            SearchRequest.builder().query(q).filterExpression(filter).topK(10).similarityThreshold(0.0).build()
        ).map { mapOf(
            "score" to it.score,
            "page" to it.metadata["page"],
            "text" to it.text?.take(120)
        ) }
    }
    private fun notFound() = ResponseStatusException(HttpStatus.NOT_FOUND)

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
