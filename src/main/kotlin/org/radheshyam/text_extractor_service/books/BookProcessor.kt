package org.radheshyam.text_extractor_service.books

import org.slf4j.LoggerFactory
import org.springframework.ai.document.Document
import org.springframework.ai.document.id.JdkSha256HexIdGenerator
import org.springframework.ai.transformer.splitter.TokenTextSplitter
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.event.EventListener
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

/**
 * Background worker. Every few seconds it takes one UPLOADED book and:
 *   1. extracts the text page by page and stores it in book_page
 *   2. splits each page into chunks, each labelled with its page number
 *   3. embeds the chunks into book_vector_store
 *   4. marks the book READY (or FAILED with the error)
 *
 * The queue is the book table itself, so nothing is lost on restart.
 */
@Component
class BookProcessor(
    private val books: BookRepository,
    private val extractor: BookTextExtractor,
    private val bookVectors: BookVectorStore
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val splitter = TokenTextSplitter.builder()
        .withChunkSize(350)               // named chunkSize(...) in some Spring AI versions
        .build()
    private val idGen = JdkSha256HexIdGenerator()
    private val f = FilterExpressionBuilder()

    /** Books left in PROCESSING by a crash go back in the queue. Remove this if you run several instances. */
    @EventListener(ApplicationReadyEvent::class)
    fun requeueStuckOnStartup() {
        val n = books.requeueStuck()
        if (n > 0) log.info("Re-queued {} book(s) left in PROCESSING", n)
    }

    @Scheduled(fixedDelayString = "\${books.processor.delay-ms:5000}")
    fun processNext() {
        val job = books.claimNext() ?: return
        log.info("Processing book {} ({})", job.id, job.fileName)
        try {
            val pages = extractor.extract(books.loadFile(job.id), job.fileName, job.contentType)
            if (pages.isEmpty()) {
                books.markFailed(job.id, "No extractable text. Scanned PDFs need OCR.")
                return
            }
            books.replacePages(job.id, pages)

            // Replace any chunks from an earlier run of this book
            bookVectors.store.delete(f.eq("bookId", job.id.toString()).build())

            val chunks = toChunks(job, pages)
            chunks.chunked(50).forEach { bookVectors.store.add(it) }

            val pageCount = pages.count { it.number > 0 }.takeIf { it > 0 }
            books.markReady(job.id, pageCount, chunks.size)
            log.info("Book {} ready: {} pages, {} chunks", job.id, pageCount ?: "n/a", chunks.size)
        } catch (e: Exception) {
            log.error("Processing book {} failed", job.id, e)
            books.markFailed(job.id, e.message ?: e.javaClass.simpleName)
        }
    }

    private fun toChunks(job: BookJob, pages: List<ExtractedPage>): List<Document> {
        val now = System.currentTimeMillis()
        var index = 0
        return pages.flatMap { page ->
            splitter.split(listOf(Document(page.text))).mapNotNull { piece ->
                val text = piece.text?.trim().orEmpty()
                if (text.isEmpty()) return@mapNotNull null

                // The label is part of the chunk text, so the model sees the page and can cite it.
                val label = if (page.number > 0) "[${job.title}, p. ${page.number}]" else "[${job.title}]"

                Document.builder()
                    .idGenerator(idGen)
                    .text("$label\n$text")
                    .metadata(buildMap<String, Any> {
                        put("bookId", job.id.toString())
                        put("owner", job.ownerId)
                        put("source", job.fileName)
                        put("chunk", index++)            // position across the whole book
                        put("ingestedAt", now)
                        if (page.number > 0) put("page", page.number)
                    })
                    .build()
            }
        }
    }
}
