package org.radheshyam.text_extractor_service.documents.application.web

import io.swagger.v3.oas.annotations.tags.Tag
import org.radheshyam.text_extractor_service.infrastructure.security.CurrentUserProvider
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import org.springframework.web.server.ResponseStatusException

import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import java.sql.ResultSet
import java.time.Instant

data class SourceSummary(
    val source: String,
    val owner: String,
    val createdAt: Instant?,
    val chunkCount: Int,
    val totalChars: Long
)

data class ChunkView(
    val id: String,
    val chunk: Int?,
    val chars: Int,
    val preview: String
)

data class SourceDetails(
    val summary: SourceSummary,
    val chunks: PageResponse<ChunkView>
)

data class PageResponse<T>(
    val content: List<T>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int
) {
    companion object {
        fun <T> of(content: List<T>, page: Int, size: Int, total: Long) =
            PageResponse(content, page, size, total, ((total + size - 1) / size).toInt())
    }
}

@Repository
class SourceRepository(private val jdbc: JdbcTemplate) {

    private val summaryColumns = """
        metadata->>'source'                       AS source,
        metadata->>'owner'                        AS owner,
        min((metadata->>'ingestedAt')::bigint)    AS ingested_at,
        count(*)                                  AS chunk_count,
        coalesce(sum(length(content)), 0)         AS total_chars
    """

    fun findSources(owner: String?, page: Int, size: Int): PageResponse<SourceSummary> {
        val where = if (owner != null) "WHERE metadata->>'owner' = ?" else ""
        val args = listOfNotNull(owner)

        val total = jdbc.queryForObject(
            """SELECT count(*) FROM (
                 SELECT 1 FROM vector_store $where
                 GROUP BY metadata->>'source', metadata->>'owner'
               ) t""",
            Long::class.java, *args.toTypedArray()
        ) ?: 0L

        val rows = jdbc.query(
            """SELECT $summaryColumns
               FROM vector_store $where
               GROUP BY 1, 2
               ORDER BY ingested_at DESC NULLS LAST, source
               LIMIT ? OFFSET ?""",
            { rs, _ -> rs.toSummary() },
            *(args + listOf(size, page * size)).toTypedArray()
        )
        return PageResponse.of(rows, page, size, total)
    }

    fun findSource(owner: String, source: String): SourceSummary? =
        jdbc.query(
            """SELECT $summaryColumns
               FROM vector_store
               WHERE metadata->>'owner' = ? AND metadata->>'source' = ?
               GROUP BY 1, 2""",
            { rs, _ -> rs.toSummary() },
            owner, source
        ).firstOrNull()

    fun findChunks(owner: String, source: String, page: Int, size: Int, total: Long): PageResponse<ChunkView> {
        val rows = jdbc.query(
            """SELECT id::text AS id,
                      (metadata->>'chunk')::int AS chunk,
                      length(content) AS chars,
                      left(content, 200) AS preview
               FROM vector_store
               WHERE metadata->>'owner' = ? AND metadata->>'source' = ?
               ORDER BY chunk NULLS LAST
               LIMIT ? OFFSET ?""",
            { rs, _ ->
                ChunkView(
                    id = rs.getString("id"),
                    chunk = rs.getObject("chunk") as Int?,
                    chars = rs.getInt("chars"),
                    preview = rs.getString("preview") ?: ""
                )
            },
            owner, source, size, page * size
        )
        return PageResponse.of(rows, page, size, total)
    }

    private fun ResultSet.toSummary() = SourceSummary(
        source = getString("source"),
        owner = getString("owner"),
        createdAt = (getObject("ingested_at") as Long?)?.let(Instant::ofEpochMilli),
        chunkCount = getInt("chunk_count"),
        totalChars = getLong("total_chars")
    )
}

@RestController
@RequestMapping("/api/v1/documents")
@Tag(name = "Documents")
class DocumentQueryController(
    private val sources: SourceRepository,
    private val currentUser: CurrentUserProvider
) {
    /** Users see their own sources; admins see everyone's, optionally filtered by owner. */
    @GetMapping("/query")
    fun list(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
        @RequestParam(required = false) owner: String?
    ): PageResponse<SourceSummary> {
        val user = currentUser.get()
        val ownerFilter = if (user.hasRole("admin")) owner else user.id
        return sources.findSources(ownerFilter, page.coerceAtLeast(0), size.coerceIn(1, 100))
    }

    /** One source's summary plus its chunks, paginated. */
    @GetMapping("/details")
    fun details(
        @RequestParam source: String,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int
    ): SourceDetails {
        val userId = currentUser.get().id
        val summary = sources.findSource(userId, source)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
        val safeSize = size.coerceIn(1, 100)
        val chunks = sources.findChunks(
            userId, source, page.coerceAtLeast(0), safeSize, summary.chunkCount.toLong()
        )
        return SourceDetails(summary, chunks)
    }
}