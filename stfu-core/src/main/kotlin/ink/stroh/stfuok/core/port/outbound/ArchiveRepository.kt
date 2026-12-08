package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.ArchiveEntry
import ink.stroh.stfuok.core.domain.ArchiveEntryId

/** Outbound port: storage of the archive, in archive order. */
interface ArchiveRepository {
    /** Stores a new entry with a new id; the id of [entry] is ignored. */
    fun add(entry: ArchiveEntry): ArchiveEntry
    fun find(id: ArchiveEntryId): ArchiveEntry?

    fun remove(id: ArchiveEntryId)

    /** The entry for exactly this path (string comparison; per-OS case rules come with C5). */
    fun findByVideoFile(videoFile: String): ArchiveEntry?
}
