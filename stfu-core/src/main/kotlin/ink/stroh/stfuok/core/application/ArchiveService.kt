package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.ArchiveEntry
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.ArchiveEntryView
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.ArchiveRepository
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import java.time.Clock

class ArchiveService(
    private val queue: QueueRepository,
    private val archive: ArchiveRepository,
    private val events: EventPublisher,
    private val clock: Clock,
) {

    /** Moves a successful upload into the archive right away (SC7). Called by the upload routine (C7), so not on a port. */
    fun archiveSuccessful(entryId: QueueEntryId): UseCaseResult<ArchiveEntryView> {
        val entry = queue.find(entryId) ?: return failure(ErrorCode.QUEUE_ENTRY_NOT_FOUND, entryId.value)
        if (entry.state != JobState.SUCCESSFUL) return failure(ErrorCode.COMMAND_NOT_ALLOWED, "ARCHIVE", entry.state)
        val archived = archive.add(ArchiveEntry(entry.accountId, entry.videoFile, entry.templateId, clock.instant()))
        queue.remove(entry.id)
        events.publishQueueEntry(EventType.QUEUE_ENTRY_REMOVED, entry)
        publish(EventType.ARCHIVE_ENTRY_ADDED, archived)
        return UseCaseResult.Success(archived.toView())
    }

    private fun publish(type: EventType, entry: ArchiveEntry) =
        events.publish(type, "archiveEntry:${entry.id.value}", entry.accountId, mapOf("videoFile" to entry.videoFile))

    private fun ArchiveEntry.toView() = ArchiveEntryView(id, accountId, videoFile, templateId, archivedAt)
}
