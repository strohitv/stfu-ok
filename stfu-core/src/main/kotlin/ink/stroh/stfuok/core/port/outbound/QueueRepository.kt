package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.QueueEntryId

/** Outbound port: storage of the upload queue, in queue order. */
interface QueueRepository {
    /** Stores a new entry with a new id and version 1; id and version of [entry] are ignored. */
    fun add(entry: QueueEntry): QueueEntry
    fun find(id: QueueEntryId): QueueEntry?
}
