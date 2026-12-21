package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.ArchiveEntry
import ink.stroh.stfuok.core.domain.ArchiveEntryId
import ink.stroh.stfuok.core.domain.Page
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.outbound.ArchiveRepository
import org.springframework.jdbc.support.GeneratedKeyHolder
import java.sql.ResultSet
import java.time.Instant

/** [ArchiveRepository] on archive_entry; archive order is id order; instants as epoch milliseconds (DEC Q68). */
class JdbcArchiveRepository(private val database: Database) : ArchiveRepository {
    private val jdbc = database.jdbc

    override fun add(entry: ArchiveEntry): ArchiveEntry {
        val keys = GeneratedKeyHolder()
        jdbc.sql(
            """
            INSERT INTO archive_entry (account_id, template_id, video_file, video_file_key, archived_at, title)
            VALUES (?, ?, ?, ?, ?, ?)
            """,
        ).params(listOf(entry.accountId.value, entry.templateId?.value, entry.videoFile, entry.videoFile.lowercase(), entry.archivedAt.toEpochMilli(), entry.title))
            .update(keys, "id")
        return entry.copy(id = ArchiveEntryId(keys.generatedId()), archivedAt = entry.archivedAt.storedPrecision())
    }

    override fun find(id: ArchiveEntryId): ArchiveEntry? =
        jdbc.sql("$SELECT WHERE id = ?").param(id.value).query { rs, _ -> rs.toEntry() }.optional().orElse(null)

    override fun forgetTemplate(templateId: TemplateId) {
        jdbc.sql("UPDATE archive_entry SET template_id = NULL WHERE template_id = ?").param(templateId.value).update()
    }

    override fun remove(id: ArchiveEntryId) {
        jdbc.sql("DELETE FROM archive_entry WHERE id = ?").param(id.value).update()
    }

    override fun findByVideoFile(videoFile: String): ArchiveEntry? =
        jdbc.sql("$SELECT WHERE video_file = ? ORDER BY id LIMIT 1").param(videoFile).query { rs, _ -> rs.toEntry() }.optional().orElse(null)

    override fun query(accountId: AccountId?, page: PageRequest): Page<ArchiveEntry> = database.inTransaction {
        val where = if (accountId == null) "" else " WHERE account_id = :accountId"
        val total = jdbc.sql("SELECT COUNT(*) FROM archive_entry$where")
            .apply { accountId?.let { param("accountId", it.value) } }
            .query { rs, _ -> rs.getInt(1) }.single()
        val items = jdbc.sql("$SELECT$where ORDER BY id LIMIT :limit OFFSET :offset")
            .apply { accountId?.let { param("accountId", it.value) } }
            .param("limit", page.limit)
            .param("offset", page.offset)
            .query { rs, _ -> rs.toEntry() }
            .list()
        Page(items, total)
    }

    override fun findVideoFiles(videoFiles: Collection<String>, caseSensitive: Boolean): Set<String> =
        storedVideoFiles(jdbc, "archive_entry", videoFiles, caseSensitive)

    private fun ResultSet.toEntry() = ArchiveEntry(
        accountId = AccountId(getString("account_id")),
        videoFile = getString("video_file"),
        templateId = getLong("template_id").takeUnless { wasNull() }?.let(::TemplateId),
        archivedAt = Instant.ofEpochMilli(getLong("archived_at")),
        id = ArchiveEntryId(getLong("id")),
        title = getString("title"),
    )

    private companion object {
        const val SELECT = "SELECT id, account_id, template_id, video_file, archived_at, title FROM archive_entry"
    }
}
