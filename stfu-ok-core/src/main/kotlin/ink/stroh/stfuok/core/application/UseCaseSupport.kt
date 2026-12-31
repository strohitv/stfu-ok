package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.QueueCommand
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.QueueEntryView
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult

/** Largest page a query may ask for (DEC Q22e). */
internal const val MAX_PAGE_SIZE = 500

internal fun failure(code: ErrorCode, vararg parameters: Any) =
    UseCaseResult.Failure(UseCaseError(code, parameters.map { it.toString() }))

/** INVALID_PAGE for a page outside the limits, null for a valid one. */
internal fun invalidPage(page: PageRequest): UseCaseResult.Failure? =
    if (page.offset < 0 || page.limit !in 1..MAX_PAGE_SIZE) failure(ErrorCode.INVALID_PAGE, page.offset, page.limit) else null

internal fun QueueEntry.toView() = QueueEntryView(
    id, version, accountId, templateId, videoFile, state, skipped, details, notice, notifications,
    error = error,
    retryAt = retryAt.takeIf { state == JobState.BROKE || state == JobState.QUOTA_REACHED },
    commands = QueueCommand.entries.filter { execute(it) != null }.toSet(),
    position = position,
    videoUploaded = videoId != null,
)

private const val QUEUE_ENTRY_PREFIX = "queueEntry:"

/** The queue entry an event of publishQueueEntry is about, null for other events. */
internal fun Event.queueEntryId(): QueueEntryId? =
    entityId.takeIf { it.startsWith(QUEUE_ENTRY_PREFIX) }?.removePrefix(QUEUE_ENTRY_PREFIX)?.toLongOrNull()?.let(::QueueEntryId)

internal fun EventPublisher.publishQueueEntry(type: EventType, entry: QueueEntry) {
    val data = mapOf(
        "videoFile" to entry.videoFile,
        "state" to entry.state.name,
        "skipped" to entry.skipped.toString(),
        "version" to entry.version.toString(),
    )
    publish(type, "$QUEUE_ENTRY_PREFIX${entry.id.value}", entry.accountId, data)
}
