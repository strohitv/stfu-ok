package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.port.inbound.ClearQueue
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.Page
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.domain.QueueFilter
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.EditDetails
import ink.stroh.stfuok.core.port.inbound.Enqueue
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.ExecuteQueueCommand
import ink.stroh.stfuok.core.port.inbound.MoveDirection
import ink.stroh.stfuok.core.port.inbound.MoveQueueEntry
import ink.stroh.stfuok.core.port.inbound.QueueEntryView
import ink.stroh.stfuok.core.port.inbound.QueuePort
import ink.stroh.stfuok.core.port.inbound.QueueQuery
import ink.stroh.stfuok.core.port.inbound.RemoveQueueEntry
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import ink.stroh.stfuok.core.port.outbound.TemplateRepository
import ink.stroh.stfuok.core.port.outbound.ThumbnailPreviewPort

class QueueService(
    private val queue: QueueRepository,
    private val templates: TemplateRepository,
    private val events: EventPublisher,
    private val videos: VideoQueuing,
    private val previews: ThumbnailPreviewPort,
) : QueuePort {

    /** Idempotent: a video that is already queued is not queued twice (spec/09 rule 4). */
    override fun enqueue(caller: CallerContext, command: Enqueue): UseCaseResult<QueueEntryView> {
        queue.findByVideoFile(command.videoFile)?.let { return UseCaseResult.Success(it.toView()) }
        val template = templates.find(command.templateId)
            ?: return failure(ErrorCode.TEMPLATE_NOT_FOUND, command.templateId.value)
        return UseCaseResult.Success(videos.add(template, command.videoFile).toView())
    }

    override fun list(caller: CallerContext, query: QueueQuery): UseCaseResult<Page<QueueEntryView>> {
        invalidPage(query.page)?.let { return it }
        val page = queue.query(query.filter, query.page)
        return UseCaseResult.Success(Page(page.items.map { it.toView() }, page.total))
    }

    override fun entry(caller: CallerContext, entryId: QueueEntryId): UseCaseResult<QueueEntryView> =
        queue.find(entryId)?.let { UseCaseResult.Success(it.toView()) } ?: failure(ErrorCode.QUEUE_ENTRY_NOT_FOUND, entryId.value)

    override fun thumbnail(caller: CallerContext, entryId: QueueEntryId, width: Int, height: Int): UseCaseResult<ByteArray?> {
        val entry = queue.find(entryId) ?: return failure(ErrorCode.QUEUE_ENTRY_NOT_FOUND, entryId.value)
        return UseCaseResult.Success(entry.details.thumbnail?.let { previews.preview(it, width, height) })
    }

    override fun execute(caller: CallerContext, command: ExecuteQueueCommand): UseCaseResult<QueueEntryView> =
        withEntry(command.entryId, command.expectedVersion) { entry ->
            val next = entry.execute(command.command)
                ?: return failure(ErrorCode.COMMAND_NOT_ALLOWED, command.command, entry.state)
            val changed = queue.update(next)
                ?: return failure(ErrorCode.VERSION_CONFLICT, command.expectedVersion, queue.find(command.entryId)?.version ?: "")
            events.publishQueueEntry(EventType.QUEUE_ENTRY_CHANGED, changed)
            UseCaseResult.Success(changed.toView())
        }

    override fun remove(caller: CallerContext, command: RemoveQueueEntry): UseCaseResult<Unit> =
        withEntry(command.entryId, command.expectedVersion) { entry ->
            queue.remove(command.entryId)
            events.publishQueueEntry(EventType.QUEUE_ENTRY_REMOVED, entry)
            UseCaseResult.Success(Unit)
        }

    override fun clear(caller: CallerContext, command: ClearQueue): UseCaseResult<Unit> {
        val entries = queue.query(QueueFilter(accountId = command.accountId), PageRequest(0, Int.MAX_VALUE)).items
        // All gone before the first event, so the upload routine starts none of them in between.
        entries.forEach { queue.remove(it.id) }
        entries.forEach { events.publishQueueEntry(EventType.QUEUE_ENTRY_REMOVED, it) }
        return UseCaseResult.Success(Unit)
    }

    override fun move(caller: CallerContext, command: MoveQueueEntry): UseCaseResult<QueueEntryView> =
        withEntry(command.entryId, command.expectedVersion) { entry ->
            val up = command.direction == MoveDirection.UP
            val other = queue.neighbour(entry.id, up)
                ?: return failure(if (up) ErrorCode.QUEUE_ENTRY_AT_START else ErrorCode.QUEUE_ENTRY_AT_END)
            val (moved, passed) = queue.swapOrder(entry, other)
                ?: return failure(ErrorCode.VERSION_CONFLICT, command.expectedVersion, queue.find(command.entryId)?.version ?: "")
            events.publishQueueEntry(EventType.QUEUE_ENTRY_CHANGED, moved)
            events.publishQueueEntry(EventType.QUEUE_ENTRY_CHANGED, passed)
            UseCaseResult.Success(moved.toView())
        }

    override fun editDetails(caller: CallerContext, command: EditDetails): UseCaseResult<QueueEntryView> =
        withEntry(command.entryId, command.expectedVersion) { entry ->
            val reopened = entry.doneSteps - entry.details.stepsAffectedBy(command.details)
            val settings = command.notifications ?: entry.notifications
            val fields = entry.changedDetails + entry.details.changedFields(command.details)
            // DEC Q254: a successful upload with reopened steps waits again; the routine sends only those.
            val state = if (entry.state == JobState.SUCCESSFUL && reopened != entry.doneSteps) JobState.NOT_STARTED else entry.state
            val changed = queue.update(entry.copy(state = state, details = command.details, doneSteps = reopened, notifications = settings, changedDetails = fields))
                ?: return failure(ErrorCode.VERSION_CONFLICT, command.expectedVersion, queue.find(command.entryId)?.version ?: "")
            events.publishQueueEntry(EventType.QUEUE_ENTRY_CHANGED, changed)
            UseCaseResult.Success(changed.toView())
        }

    /** The entries the upload routine (C7) may take, in queue order. Internal to the core, so not on the port. */
    fun uploadCandidates(): List<QueueEntry> =
        queue.query(QueueFilter(states = setOf(JobState.NOT_STARTED, JobState.INTERRUPTED)), PageRequest(0, Int.MAX_VALUE))
            .items.filter { it.readyForUpload }

    /** Runs [action] on the entry if it exists and still has [expectedVersion] (spec/09 rule 4). */
    private inline fun <T> withEntry(
        id: QueueEntryId,
        expectedVersion: Long,
        action: (QueueEntry) -> UseCaseResult<T>,
    ): UseCaseResult<T> {
        val entry = queue.find(id) ?: return failure(ErrorCode.QUEUE_ENTRY_NOT_FOUND, id.value)
        if (entry.version != expectedVersion) {
            return failure(ErrorCode.VERSION_CONFLICT, expectedVersion, entry.version)
        }
        return action(entry)
    }
}
