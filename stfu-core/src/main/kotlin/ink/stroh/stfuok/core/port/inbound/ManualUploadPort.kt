package ink.stroh.stfuok.core.port.inbound

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.DraftId
import ink.stroh.stfuok.core.domain.NotificationSettings
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.VideoDetails

/**
 * Inbound port for adding videos by hand (the add-videos dialog W3, analysis/02 U11-U14, DEC Q1, Q56-Q59):
 * videos are prepared as drafts, may get another template, and are queued on confirm or dropped on discard.
 * The UI holds the editable draft values; the core keeps each draft's script session and template.
 */
interface ManualUploadPort {
    @RequiresPermission(Permission.CONTROL_QUEUE)
    fun prepare(caller: CallerContext, command: PrepareVideos): UseCaseResult<PreparedVideos>

    @RequiresPermission(Permission.CONTROL_QUEUE)
    fun applyTemplate(caller: CallerContext, command: ApplyTemplate): UseCaseResult<List<VideoDraft>>

    /** Queues the drafts in the given order with the edited values; all or nothing. */
    @RequiresPermission(Permission.CONTROL_QUEUE)
    fun confirm(caller: CallerContext, drafts: List<ConfirmDraft>): UseCaseResult<List<QueueEntryView>>

    /** Drops drafts without their cleanup script; unknown ids are ignored. */
    @RequiresPermission(Permission.CONTROL_QUEUE)
    fun discard(caller: CallerContext, draftIds: List<DraftId>): UseCaseResult<Unit>
}

/** [accountId] owns the directories searched for templates and files without one (DEC Q57). */
data class PrepareVideos(val accountId: AccountId, val files: List<String>)

/** The drafts in the prepared order, and the files that do not exist. */
data class PreparedVideos(val drafts: List<VideoDraft>, val missing: List<String> = emptyList())

data class ApplyTemplate(val draftIds: List<DraftId>, val templateId: TemplateId)

data class ConfirmDraft(val draftId: DraftId, val details: VideoDetails, val notifications: NotificationSettings)

/** Whether the file of a draft is already in the queue or the archive (DEC Q59). */
enum class DraftDuplicate { QUEUED, ARCHIVED }

data class VideoDraft(
    val id: DraftId,
    val videoFile: String,
    val accountId: AccountId,
    /** Null for the empty default template. */
    val templateId: TemplateId?,
    val details: VideoDetails,
    val notifications: NotificationSettings,
    val moveTarget: String?,
    val duplicate: DraftDuplicate? = null,
)
