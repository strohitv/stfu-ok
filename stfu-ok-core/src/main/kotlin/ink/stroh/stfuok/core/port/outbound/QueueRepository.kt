package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.ResumeData
import ink.stroh.stfuok.core.domain.Page
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.domain.QueueFilter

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

    /**
     * Saves the resume data of the entry [id] (null clears it) without a new version, so a running upload never
     * blocks an edit of the entry (DEC Q252). Nothing happens for an unknown id.
     */
    fun saveResumeData(id: QueueEntryId, resumeData: ResumeData?)

    /** The entry right before ([up]) or after the entry [id] in the order of the whole queue; null at the end or for an unknown id (DEC N2). */
    fun neighbour(id: QueueEntryId, up: Boolean): QueueEntry?

    /**
     * Swaps the queue positions of [first] and [second] in one transaction and stores both as their next version
     * (DEC N2); returns them as stored.
     */
    fun swapOrder(first: QueueEntry, second: QueueEntry): Pair<QueueEntry, QueueEntry>?

    /** The entry for exactly this path (string comparison; per-OS case rules come with C5). */
    fun findByVideoFile(videoFile: String): QueueEntry?

    /** The matching entries in queue order, one page of them, with the number of all matches. */
    fun query(filter: QueueFilter, page: PageRequest): Page<QueueEntry>

    /**
     * Which of [videoFiles] are stored, compared with or without case (DEC
     * Q26); one lookup for many files (DEC Q29i). Returns them as given.
     */
    fun findVideoFiles(videoFiles: Collection<String>, caseSensitive: Boolean): Set<String>
}
