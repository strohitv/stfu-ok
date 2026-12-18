package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.ArchiveEntry
import ink.stroh.stfuok.core.domain.ArchiveEntryId
import ink.stroh.stfuok.core.domain.Page
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.TemplateId

/** Outbound port: storage of the archive, in archive order. */
interface ArchiveRepository {
    /** Stores a new entry with a new id; the id of [entry] is ignored. */
    fun add(entry: ArchiveEntry): ArchiveEntry
    fun find(id: ArchiveEntryId): ArchiveEntry?

    fun remove(id: ArchiveEntryId)

    /** The entry for exactly this path (string comparison; per-OS case rules come with C5). */
    fun findByVideoFile(videoFile: String): ArchiveEntry?

    /** The entries of [accountId] (all if null) in archive order, one page of them, with the number of all matches. */
    fun query(accountId: AccountId?, page: PageRequest): Page<ArchiveEntry>

    /**
     * Which of [videoFiles] are stored, compared with or without case (DEC
     * Q26); one lookup for many files (DEC Q29i). Returns them as given.
     */
    fun findVideoFiles(videoFiles: Collection<String>, caseSensitive: Boolean): Set<String>

    /** The entries of a deleted template keep no reference to it (DEC Q175). */
    fun forgetTemplate(templateId: TemplateId)
}
