package ink.stroh.stfuok.adapter.ui.addvideos

import ink.stroh.stfuok.core.domain.DraftId
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.NotificationSettings
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.inbound.ApplyTemplate
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.ConfirmDraft
import ink.stroh.stfuok.core.port.inbound.DraftDuplicate
import ink.stroh.stfuok.core.port.inbound.ManualUploadPort
import ink.stroh.stfuok.core.port.inbound.PrepareVideos
import ink.stroh.stfuok.core.port.inbound.PreparedVideos
import ink.stroh.stfuok.core.port.inbound.QueueEntryView
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.inbound.VideoDraft

/**
 * Drafts in memory: a file under "/missing" does not exist, [duplicates] marks files; a draft's title is its file name,
 * or "<template id>:<file name>" after applyTemplate. Records every call.
 */
class FakeManualUploadPort(private val inCore: () -> Boolean = { true }) : ManualUploadPort {
    val calls = mutableListOf<String>()
    val duplicates = mutableMapOf<String, DraftDuplicate>()
    var confirmRefusal: UseCaseError? = null
    private val drafts = mutableMapOf<DraftId, VideoDraft>()
    private var nextId = 1L

    private fun called(call: String) {
        check(inCore()) { "$call outside the core executor" }
        calls += call
    }

    override fun prepare(caller: CallerContext, command: PrepareVideos): UseCaseResult<PreparedVideos> {
        called("prepare ${command.accountId.value} ${command.files}")
        val (missing, existing) = command.files.partition { it.startsWith("/missing") }
        val prepared = existing.map { file ->
            VideoDraft(
                DraftId(nextId++), file, command.accountId, null, VideoDetails(title = file.substringAfterLast('/')), NotificationSettings(),
                null, duplicates[file],
            ).also { drafts[it.id] = it }
        }
        return UseCaseResult.Success(PreparedVideos(prepared, missing))
    }

    override fun applyTemplate(caller: CallerContext, command: ApplyTemplate): UseCaseResult<List<VideoDraft>> {
        called("applyTemplate ${command.draftIds.map { it.value }} ${command.templateId.value}")
        return UseCaseResult.Success(
            command.draftIds.map { id ->
                val draft = drafts.getValue(id)
                draft.copy(templateId = command.templateId, details = VideoDetails(title = "${command.templateId.value}:${draft.videoFile.substringAfterLast('/')}"))
                    .also { drafts[id] = it }
            },
        )
    }

    override fun confirm(caller: CallerContext, drafts: List<ConfirmDraft>): UseCaseResult<List<QueueEntryView>> {
        called("confirm " + drafts.joinToString { "${it.draftId.value}=${it.details.title}" })
        confirmRefusal?.let { return UseCaseResult.Failure(it) }
        return UseCaseResult.Success(
            drafts.map { QueueEntryView(QueueEntryId(it.draftId.value), 1, this.drafts.getValue(it.draftId).accountId, null, "", JobState.NOT_STARTED, false, it.details) },
        )
    }

    override fun discard(caller: CallerContext, draftIds: List<DraftId>): UseCaseResult<Unit> {
        called("discard ${draftIds.map { it.value }}")
        return UseCaseResult.Success(Unit)
    }

    /** For tests that need a template id. */
    fun template(id: Long) = TemplateId(id)
}
