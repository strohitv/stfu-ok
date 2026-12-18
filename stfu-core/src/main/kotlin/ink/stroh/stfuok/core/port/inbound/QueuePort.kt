package ink.stroh.stfuok.core.port.inbound

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.JobNotice
import ink.stroh.stfuok.core.domain.JobError
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.NotificationSettings
import ink.stroh.stfuok.core.domain.Page
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.QueueCommand
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.domain.QueueFilter
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.VideoDetails
import java.time.Instant

/** Inbound port for the upload queue. */
interface QueuePort {
    @RequiresPermission(Permission.CONTROL_QUEUE)
    fun enqueue(caller: CallerContext, command: Enqueue): UseCaseResult<QueueEntryView>

    @RequiresPermission(Permission.READ)
    fun list(caller: CallerContext, query: QueueQuery): UseCaseResult<Page<QueueEntryView>>

    /** One entry, for example after a change event (DEC M1). */
    @RequiresPermission(Permission.READ)
    fun entry(caller: CallerContext, entryId: QueueEntryId): UseCaseResult<QueueEntryView>

    /** PNG preview of the entry's thumbnail fitted into [width] x [height]; null shows the UI's placeholder (DEC Q139). */
    @RequiresPermission(Permission.READ)
    fun thumbnail(caller: CallerContext, entryId: QueueEntryId, width: Int, height: Int): UseCaseResult<ByteArray?>

    @RequiresPermission(Permission.CONTROL_QUEUE)
    fun execute(caller: CallerContext, command: ExecuteQueueCommand): UseCaseResult<QueueEntryView>

    /** "x" (old W1, DEC Q216, W2): removes every entry of the account in queue order; a running upload stops. */
    @RequiresPermission(Permission.CONTROL_QUEUE)
    fun clear(caller: CallerContext, command: ClearQueue): UseCaseResult<Unit>

    /** Takes an entry off the queue ("Aus der Liste entfernen" in the old app, DEC Q22c). */
    @RequiresPermission(Permission.CONTROL_QUEUE)
    fun remove(caller: CallerContext, command: RemoveQueueEntry): UseCaseResult<Unit>

    /** Moves an entry one place up or down in the queue ("Nach oben / unten schieben" in the old app, DEC N3). */
    @RequiresPermission(Permission.CONTROL_QUEUE)
    fun move(caller: CallerContext, command: MoveQueueEntry): UseCaseResult<QueueEntryView>

    /** Changes the details of a queued job; finished steps they affect run again (analysis/04 1.7, DEC Q33b). */
    @RequiresPermission(Permission.CONTROL_QUEUE)
    fun editDetails(caller: CallerContext, command: EditDetails): UseCaseResult<QueueEntryView>
}

/** Adds a video to the queue; the entry belongs to the account of the template. */
data class Enqueue(val videoFile: String, val templateId: TemplateId)

/** Runs [command] on the entry if it still has [expectedVersion] (spec/09 rule 4). */
data class ExecuteQueueCommand(val entryId: QueueEntryId, val expectedVersion: Long, val command: QueueCommand)

/** Every entry of [accountId] (DEC W2). */
data class ClearQueue(val accountId: AccountId)

data class RemoveQueueEntry(val entryId: QueueEntryId, val expectedVersion: Long)

/** Moves the entry one place towards the start ([MoveDirection.UP]) or the end of the queue if it still has [expectedVersion] (DEC N3). */
data class MoveQueueEntry(val entryId: QueueEntryId, val expectedVersion: Long, val direction: MoveDirection)

enum class MoveDirection { UP, DOWN }

/** [notifications] null keeps the entry's settings (DEC Q60). */
data class EditDetails(
    val entryId: QueueEntryId,
    val expectedVersion: Long,
    val details: VideoDetails,
    val notifications: NotificationSettings? = null,
)

data class QueueQuery(val filter: QueueFilter = QueueFilter(), val page: PageRequest = PageRequest(0, 50))

/** A queue entry as other adapters see it: never with the resume handle (spec/05). */
data class QueueEntryView(
    val id: QueueEntryId,
    val version: Long,
    val accountId: AccountId,
    val templateId: TemplateId?,
    val videoFile: String,
    val state: JobState,
    val skipped: Boolean,
    val details: VideoDetails = VideoDetails(),
    /** Why the upload started over, if it did (spec/05, DEC Q34f). */
    val notice: JobNotice? = null,
    /** Copied from the template when queued, editable per video (DEC Q49, Q60). */
    val notifications: NotificationSettings = NotificationSettings(),
    /** Why the entry is ERROR, else null (DEC M1). */
    val error: JobError? = null,
    /** When a BROKE or QUOTA_REACHED entry tries again, else null (DEC Q143). */
    val retryAt: Instant? = null,
    /** The commands the entry accepts now (DEC Q140). */
    val commands: Set<QueueCommand> = emptySet(),
    /** The place in the queue order: a smaller position comes first (DEC N4). */
    val position: Long = 0,
    /** The video is on YouTube already; insert-only options no longer apply (DEC W2). */
    val videoUploaded: Boolean = false,
)
