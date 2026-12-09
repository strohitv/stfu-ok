package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.DraftId
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.port.inbound.ApplyTemplate
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.ConfirmDraft
import ink.stroh.stfuok.core.port.inbound.ManualUploadPort
import ink.stroh.stfuok.core.port.inbound.PrepareVideos
import ink.stroh.stfuok.core.port.inbound.PreparedVideos
import ink.stroh.stfuok.core.port.inbound.QueueEntryView
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.inbound.VideoDraft
import ink.stroh.stfuok.core.port.outbound.WatchPathRepository

/** The add-videos dialog's use cases (analysis/02 U11-U14, DEC Q56-Q59). */
class ManualUploadService(
    private val watchPaths: WatchPathRepository,
    private val selector: TemplateSelector,
    private val evaluator: TemplateEvaluator,
) : ManualUploadPort {
    private var lastDraftId = 0L

    override fun prepare(caller: CallerContext, command: PrepareVideos): UseCaseResult<PreparedVideos> {
        val directories = watchPaths.findByAccount(command.accountId)
        val drafts = command.files.map { file ->
            val template = selector.select(file, directories, command.accountId)
            val evaluated = evaluator.evaluate(template, file)
            VideoDraft(
                DraftId(++lastDraftId), file, template.accountId, template.id.takeIf { it != Template.EMPTY_ID }, evaluated.details, template.notifications, null,
            )
        }
        return UseCaseResult.Success(PreparedVideos(drafts))
    }

    override fun applyTemplate(caller: CallerContext, command: ApplyTemplate): UseCaseResult<List<VideoDraft>> = TODO()

    override fun confirm(caller: CallerContext, drafts: List<ConfirmDraft>): UseCaseResult<List<QueueEntryView>> = TODO()

    override fun discard(caller: CallerContext, draftIds: List<DraftId>): UseCaseResult<Unit> = TODO()
}
