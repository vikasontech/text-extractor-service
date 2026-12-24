package org.radheshyam.text_extractor_service.books

import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.RowMapper
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Repository
class BookRepository(private val jdbcTemplate: JdbcTemplate) {

    private val jdbc = JdbcClient.create(jdbcTemplate)

    private val viewMapper = RowMapper { rs, _ ->
        BookView(
            id = rs.getObject("id", UUID::class.java),
            title = rs.getString("title"),
            fileName = rs.getString("file_name"),
            status = rs.getString("status"),
            pageCount = rs.getObject("page_count") as Int?,
            chunkCount = rs.getObject("chunk_count") as Int?,
            sizeBytes = rs.getLong("size_bytes"),
            error = rs.getString("error"),
            createdAt = rs.getTimestamp("created_at").toInstant()
        )
    }

    private val viewColumns =
        "id, title, file_name, status, page_count, chunk_count, size_bytes, error, created_at"

    // ---------- upload ----------

    fun findIdByHash(ownerId: String, sha256: String): UUID? =
        jdbc.sql("SELECT id FROM book WHERE owner_id = :o AND sha256 = :s")
            .param("o", ownerId).param("s", sha256)
            .query(UUID::class.java).optional().orElse(null)

    @Transactional
    fun create(
        ownerId: String, title: String, fileName: String,
        contentType: String?, bytes: ByteArray, sha256: String
    ): UUID {
        val id = UUID.randomUUID()
        jdbc.sql(
            """INSERT INTO book (id, owner_id, title, file_name, content_type, size_bytes, sha256, status)
               VALUES (:id, :o, :t, :f, :ct, :sz, :s, 'UPLOADED')"""
        )
            .param("id", id).param("o", ownerId).param("t", title).param("f", fileName)
            .param("ct", contentType).param("sz", bytes.size.toLong()).param("s", sha256)
            .update()
        jdbc.sql("INSERT INTO book_file (book_id, data) VALUES (:id, :d)")
            .param("id", id).param("d", bytes)
            .update()
        return id
    }

    // ---------- read ----------

    fun find(id: UUID, ownerId: String): BookView? =
        jdbc.sql("SELECT $viewColumns FROM book WHERE id = :id AND owner_id = :o")
            .param("id", id).param("o", ownerId)
            .query(viewMapper).optional().orElse(null)

    fun list(ownerId: String, page: Int, size: Int): PagedResult<BookView> {
        val total = jdbc.sql("SELECT count(*) FROM book WHERE owner_id = :o")
            .param("o", ownerId)
            .query(Long::class.javaObjectType).single()
        val rows = jdbc.sql(
            """SELECT $viewColumns FROM book WHERE owner_id = :o
               ORDER BY created_at DESC LIMIT :lim OFFSET :off"""
        )
            .param("o", ownerId).param("lim", size).param("off", page * size)
            .query(viewMapper).list()
        return PagedResult.of(rows, page, size, total)
    }

    fun findPage(bookId: UUID, ownerId: String, page: Int): BookPageText? =
        jdbc.sql(
            """SELECT p.text FROM book_page p JOIN book b ON b.id = p.book_id
               WHERE b.id = :id AND b.owner_id = :o AND p.page = :p"""
        )
            .param("id", bookId).param("o", ownerId).param("p", page)
            .query(String::class.java).optional()
            .map { BookPageText(bookId, page, it) }
            .orElse(null)

    // ---------- processing ----------

    /** Atomically takes the oldest UPLOADED book. SKIP LOCKED keeps two app instances from taking the same one. */
    fun claimNext(): BookJob? =
        jdbc.sql(
            """UPDATE book SET status = 'PROCESSING', updated_at = now()
               WHERE id = (
                   SELECT id FROM book WHERE status = 'UPLOADED'
                   ORDER BY created_at LIMIT 1 FOR UPDATE SKIP LOCKED
               )
               RETURNING id, owner_id, title, file_name, content_type"""
        )
            .query { rs, _ ->
                BookJob(
                    id = rs.getObject("id", UUID::class.java),
                    ownerId = rs.getString("owner_id"),
                    title = rs.getString("title"),
                    fileName = rs.getString("file_name"),
                    contentType = rs.getString("content_type")
                )
            }
            .optional().orElse(null)

    fun loadFile(bookId: UUID): ByteArray =
        jdbc.sql("SELECT data FROM book_file WHERE book_id = :id")
            .param("id", bookId)
            .query(ByteArray::class.java).single()

    @Transactional
    fun replacePages(bookId: UUID, pages: List<ExtractedPage>) {
        jdbcTemplate.update("DELETE FROM book_page WHERE book_id = ?", bookId)
        jdbcTemplate.batchUpdate(
            "INSERT INTO book_page (book_id, page, text) VALUES (?, ?, ?)",
            pages, 200
        ) { ps, p ->
            ps.setObject(1, bookId)
            ps.setInt(2, p.number)
            ps.setString(3, p.text)
        }
    }

    fun markReady(bookId: UUID, pageCount: Int?, chunkCount: Int) {
        jdbc.sql(
            """UPDATE book SET status = 'READY', page_count = :p, chunk_count = :c,
                              error = NULL, updated_at = now()
               WHERE id = :id"""
        )
            .param("p", pageCount).param("c", chunkCount).param("id", bookId)
            .update()
    }

    fun markFailed(bookId: UUID, error: String) {
        jdbc.sql("UPDATE book SET status = 'FAILED', error = :e, updated_at = now() WHERE id = :id")
            .param("e", error.take(2000)).param("id", bookId)
            .update()
    }

    /** Puts books left in PROCESSING by a crash back in the queue. Only safe with a single app instance. */
    fun requeueStuck(): Int =
        jdbc.sql("UPDATE book SET status = 'UPLOADED', updated_at = now() WHERE status = 'PROCESSING'")
            .update()

    fun requeue(bookId: UUID, ownerId: String): Boolean =
        jdbc.sql(
            """UPDATE book SET status = 'UPLOADED', error = NULL, updated_at = now()
               WHERE id = :id AND owner_id = :o AND status IN ('READY', 'FAILED')"""
        )
            .param("id", bookId).param("o", ownerId)
            .update() > 0

    // ---------- delete ----------

    /** Deletes the book; its file and pages go with it (ON DELETE CASCADE). */
    fun delete(bookId: UUID, ownerId: String): Boolean =
        jdbc.sql("DELETE FROM book WHERE id = :id AND owner_id = :o")
            .param("id", bookId).param("o", ownerId)
            .update() > 0
}
