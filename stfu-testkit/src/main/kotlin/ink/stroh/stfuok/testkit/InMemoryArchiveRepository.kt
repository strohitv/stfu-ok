package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.ArchiveEntry
import ink.stroh.stfuok.core.domain.ArchiveEntryId
import ink.stroh.stfuok.core.domain.Page
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.port.outbound.ArchiveRepository

/** In-memory fake of [ArchiveRepository]. */
class InMemoryArchiveRepository : ArchiveRepository {
    private val entries = mutableListOf<ArchiveEntry>()
    private var lastId = 0L

    override fun add(entry: ArchiveEntry): ArchiveEntry {
        val stored = entry.copy(id = ArchiveEntryId(++lastId))
        entries += stored
        return stored
    }

    override fun find(id: ArchiveEntryId): ArchiveEntry? = entries.find { it.id == id }

    override fun forgetTemplate(templateId: TemplateId) {
        entries.replaceAll { if (it.templateId == templateId) it.copy(templateId = null) else it }
    }

    override fun remove(id: ArchiveEntryId) {
        entries.removeIf { it.id == id }
    }

    override fun findByVideoFile(videoFile: String): ArchiveEntry? = entries.find { it.videoFile == videoFile }

    override fun query(accountId: AccountId?, page: PageRequest): Page<ArchiveEntry> {
        val matching = entries.filter { accountId == null || it.accountId == accountId }
        return Page(matching.drop(page.offset).take(page.limit), matching.size)
    }

    override fun findVideoFiles(videoFiles: Collection<String>, caseSensitive: Boolean): Set<String> =
        videoFiles.filter { candidate -> entries.any { it.videoFile.equals(candidate, ignoreCase = !caseSensitive) } }.toSet()
}
