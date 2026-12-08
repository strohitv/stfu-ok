package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.QueueEntryId

/** Outbound port: storage of the upload queue, in queue order. */
interface QueueRepository {
    /** Stores a new entry with a new id and version 1; id and version of [entry] are ignored. */
    fun add(entry: QueueEntry): QueueEntry
    fun find(id: QueueEntryId): QueueEntry?

    /**
     * Stores [changed] if the stored entry still has the version of [changed],
     * and returns it with the next version; returns null if it was changed
     * in between or is gone (optimistic concurrency).
     */
    fun update(changed: QueueEntry): QueueEntry?

    fun remove(id: QueueEntryId)

    /** The entry for exactly this path (string comparison; per-OS case rules come with C5). */
    fun findByVideoFile(videoFile: String): QueueEntry?
}
