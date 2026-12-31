package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.ArchiveEntry
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.Page
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.port.inbound.AddToArchive
import ink.stroh.stfuok.core.port.inbound.ArchiveEntryView
import ink.stroh.stfuok.core.port.inbound.ArchivePort
import ink.stroh.stfuok.core.port.inbound.ArchiveQuery
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.DeleteArchiveEntry
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.MoveBackToQueue
import ink.stroh.stfuok.core.port.inbound.QueueEntryView
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.ArchiveRepository
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import ink.stroh.stfuok.core.port.outbound.TransactionPort
import java.time.Clock

class ArchiveService(
    private val queue: QueueRepository,
    private val archive: ArchiveRepository,
    private val events: EventPublisher,
    private val clock: Clock,
    private val transactions: TransactionPort,
    private val videos: VideoQueuing,
) : ArchivePort {

    override fun list(caller: CallerContext, query: ArchiveQuery): UseCaseResult<Page<ArchiveEntryView>> {
        invalidPage(query.page)?.let { return it }
        val page = archive.query(query.accountId, query.page)
        return UseCaseResult.Success(Page(page.items.map { it.toView() }, page.total))
    }

    override fun delete(caller: CallerContext, command: DeleteArchiveEntry): UseCaseResult<Unit> {
        val entry = archive.find(command.entryId) ?: return failure(ErrorCode.ARCHIVE_ENTRY_NOT_FOUND, command.entryId.value)
        archive.remove(command.entryId)
        publish(EventType.ARCHIVE_ENTRY_REMOVED, entry)
        return UseCaseResult.Success(Unit)
    }

    override fun moveBack(caller: CallerContext, command: MoveBackToQueue): UseCaseResult<QueueEntryView> {
        val entry = archive.find(command.entryId) ?: return failure(ErrorCode.ARCHIVE_ENTRY_NOT_FOUND, command.entryId.value)
        // Announced in the old order; queued first, then removed, so that template scripts run before the first
        // write of the transaction and no other writer waits for them (SQLite has a single writer).
        publish(EventType.ARCHIVE_ENTRY_REMOVED, entry)
        val queued = transactions.inTransaction {
            val queued = queue.findByVideoFile(entry.videoFile)
                ?: if (entry.templateId == null) {
                    videos.addByPath(entry.accountId, entry.videoFile)
                } else {
                    videos.addWithoutTemplate(QueueEntry(entry.accountId, entry.templateId, entry.videoFile))
                }
            archive.remove(entry.id)
            queued
        }
        return UseCaseResult.Success(queued.toView())
    }

    override fun add(caller: CallerContext, command: AddToArchive): UseCaseResult<List<ArchiveEntryView>> {
        val added = command.videoFiles.distinct()
            .filter { archive.findByVideoFile(it) == null }
            .map { archive.add(ArchiveEntry(command.accountId, it, null, clock.instant())) }
            .onEach { publish(EventType.ARCHIVE_ENTRY_ADDED, it) }
        return UseCaseResult.Success(added.map { it.toView() })
    }

    /**
     * Adds a successful upload to the archive right away (SC7); it stays in the queue, so it can still be edited
     * (DEC Q253). Called by the upload routine (C7), so not on a port.
     */
    fun archiveSuccessful(entryId: QueueEntryId): UseCaseResult<ArchiveEntryView> {
        val entry = queue.find(entryId) ?: return failure(ErrorCode.QUEUE_ENTRY_NOT_FOUND, entryId.value)
        if (entry.state != JobState.SUCCESSFUL) return failure(ErrorCode.COMMAND_NOT_ALLOWED, "ARCHIVE", entry.state)
        // An edited upload that finishes again (DEC Q254) keeps its one archive entry.
        archive.findByVideoFile(entry.videoFile)?.let { return UseCaseResult.Success(it.toView()) }
        val archived = archive.add(ArchiveEntry(entry.accountId, entry.videoFile, entry.templateId, clock.instant(), title = entry.details.title.ifBlank { null }))
        publish(EventType.ARCHIVE_ENTRY_ADDED, archived)
        return UseCaseResult.Success(archived.toView())
    }

    private fun publish(type: EventType, entry: ArchiveEntry) =
        events.publish(type, "archiveEntry:${entry.id.value}", entry.accountId, mapOf("videoFile" to entry.videoFile))

    private fun ArchiveEntry.toView() = ArchiveEntryView(id, accountId, videoFile, templateId, archivedAt, title)
}
