package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.Page
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.domain.QueueFilter
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.Enqueue
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.ExecuteQueueCommand
import ink.stroh.stfuok.core.port.inbound.QueueEntryView
import ink.stroh.stfuok.core.port.inbound.QueuePort
import ink.stroh.stfuok.core.port.inbound.QueueQuery
import ink.stroh.stfuok.core.port.inbound.RemoveQueueEntry
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import ink.stroh.stfuok.core.port.outbound.TemplateRepository

class QueueService(
    private val queue: QueueRepository,
    private val templates: TemplateRepository,
    private val events: EventPublisher,
) : QueuePort {

    /** Idempotent: a video that is already queued is not queued twice (spec/09 rule 4). */
    override fun enqueue(caller: CallerContext, command: Enqueue): UseCaseResult<QueueEntryView> {
        queue.findByVideoFile(command.videoFile)?.let { return UseCaseResult.Success(it.toView()) }
        val template = templates.find(command.templateId)
            ?: return failure(ErrorCode.TEMPLATE_NOT_FOUND, command.templateId.value)
        val added = queue.add(QueueEntry.forTemplate(template, command.videoFile))
        publish(EventType.QUEUE_ENTRY_ADDED, added)
        return UseCaseResult.Success(added.toView())
    }

    override fun list(caller: CallerContext, query: QueueQuery): UseCaseResult<Page<QueueEntryView>> {
        if (query.page.offset < 0 || query.page.limit !in 1..MAX_PAGE_SIZE) {
            return failure(ErrorCode.INVALID_PAGE, query.page.offset, query.page.limit)
        }
        val page = queue.query(query.filter, query.page)
        return UseCaseResult.Success(Page(page.items.map { it.toView() }, page.total))
    }

    override fun execute(caller: CallerContext, command: ExecuteQueueCommand): UseCaseResult<QueueEntryView> =
        withEntry(command.entryId, command.expectedVersion) { entry ->
            val next = entry.execute(command.command)
                ?: return failure(ErrorCode.COMMAND_NOT_ALLOWED, command.command, entry.state)
            val changed = queue.update(next)
                ?: return failure(ErrorCode.VERSION_CONFLICT, command.expectedVersion, queue.find(command.entryId)?.version ?: "")
            publish(EventType.QUEUE_ENTRY_CHANGED, changed)
            UseCaseResult.Success(changed.toView())
        }

    override fun remove(caller: CallerContext, command: RemoveQueueEntry): UseCaseResult<Unit> =
        withEntry(command.entryId, command.expectedVersion) { entry ->
            queue.remove(command.entryId)
            publish(EventType.QUEUE_ENTRY_REMOVED, entry)
            UseCaseResult.Success(Unit)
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

    private fun publish(type: EventType, entry: QueueEntry) {
        val data = mapOf(
            "videoFile" to entry.videoFile,
            "state" to entry.state.name,
            "skipped" to entry.skipped.toString(),
            "version" to entry.version.toString(),
        )
        events.publish(type, "queueEntry:${entry.id.value}", entry.accountId, data)
    }

    private fun failure(code: ErrorCode, vararg parameters: Any) =
        UseCaseResult.Failure(UseCaseError(code, parameters.map { it.toString() }))

    private fun QueueEntry.toView() = QueueEntryView(id, version, accountId, templateId, videoFile, state, skipped)

    companion object {
        /** Largest page a query may ask for (DEC Q22e). */
        const val MAX_PAGE_SIZE = 500
    }
}
