package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.DraftId
import ink.stroh.stfuok.core.domain.FileEntry
import ink.stroh.stfuok.core.domain.SearchOrder
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.port.inbound.ApplyTemplate
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.ConfirmDraft
import ink.stroh.stfuok.core.port.inbound.DraftDuplicate
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.ManualUploadPort
import ink.stroh.stfuok.core.port.inbound.PrepareVideos
import ink.stroh.stfuok.core.port.inbound.PreparedVideos
import ink.stroh.stfuok.core.port.inbound.QueueEntryView
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.inbound.VideoDraft
import ink.stroh.stfuok.core.port.outbound.ArchiveRepository
import ink.stroh.stfuok.core.port.outbound.FileSystemPort
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import ink.stroh.stfuok.core.port.outbound.ScriptSession
import ink.stroh.stfuok.core.port.outbound.TemplateRepository
import ink.stroh.stfuok.core.port.outbound.WatchPathRepository
import java.time.Clock
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** The add-videos dialog's use cases (analysis/02 U11-U14, DEC Q56-Q59). */
class ManualUploadService(
    private val watchPaths: WatchPathRepository,
    private val selector: TemplateSelector,
    private val evaluator: TemplateEvaluator,
    private val fs: FileSystemPort,
    private val queue: QueueRepository,
    private val archive: ArchiveRepository,
    private val templates: TemplateRepository,
    private val clock: Clock,
    private val videos: VideoQueuing,
) : ManualUploadPort {
    private var lastDraftId = 0L

    /** One publish schedule per template for the dialog session (DEC Q58). */
    private val schedules = mutableMapOf<TemplateId, PublishSchedule>()

    /** What the core keeps of each draft until it is confirmed or discarded (DEC Q56). */
    private class Prepared(
        val template: Template,
        val videoFile: String,
        val moveTarget: String?,
        val session: ScriptSession,
        /** Whether the template's schedule gave this draft a slot (DEC Q58). */
        val slotted: Boolean,
    )

    private val prepared = mutableMapOf<DraftId, Prepared>()

    override fun prepare(caller: CallerContext, command: PrepareVideos): UseCaseResult<PreparedVideos> {
        val directories = watchPaths.findByAccount(command.accountId)
        val drafts = inPreparedOrder(command.files, directories).map { file ->
            val moveTarget = selector.closest(file, directories)?.takeIf { it.moveAfterUpload }?.moveTarget
            draft(DraftId(++lastDraftId), selector.select(file, directories, command.accountId), file, moveTarget)
        }
        return UseCaseResult.Success(PreparedVideos(drafts, command.files.filter { fs.stat(it) == null }))
    }

    /** The dialog session lasts while drafts exist; then the schedules start again from the stored suggestions. */
    private fun endSessionWhenEmpty() {
        if (prepared.isEmpty()) schedules.clear()
    }

    /** Starts at the template's suggestion, else at the next full hour (DEC Q42g, Q58). */
    private fun scheduleOf(template: Template): PublishSchedule {
        val nextFullHour = LocalDateTime.now(clock).truncatedTo(ChronoUnit.HOURS).plusHours(1)
        return PublishSchedule(template.publishTimes, template.nextUploadSuggestion ?: nextFullHour, null, clock)
    }

    /** DEC Q59: marked only; the user decides. */
    private fun duplicate(file: String): DraftDuplicate? = when {
        queue.findByVideoFile(file) != null -> DraftDuplicate.QUEUED
        archive.findByVideoFile(file) != null -> DraftDuplicate.ARCHIVED
        else -> null
    }

    /**
     * Groups the files by nearest directory in order of first appearance, each group in its directory's search order;
     * a file without a directory stays alone where it was given (analysis/02 W3).
     */
    private fun inPreparedOrder(files: List<String>, directories: List<WatchPath>): List<String> {
        val groups = linkedMapOf<Any, MutableList<FileEntry>>()
        for (file in files) {
            val entry = fs.stat(file) ?: continue
            val directory = selector.closest(file, directories)
            groups.getOrPut(directory ?: Any()) { mutableListOf() } += entry
        }
        return groups.flatMap { (key, entries) ->
            val order = (key as? WatchPath)?.searchOrder ?: SearchOrder.NAME_ASCENDING
            entries.sortedWith(order.comparator).map { it.path }
        }
    }

    override fun applyTemplate(caller: CallerContext, command: ApplyTemplate): UseCaseResult<List<VideoDraft>> {
        // DEC Q176, Q178: a template in the recycle bin is not offered and cannot be applied.
        val template = templates.find(command.templateId)?.takeIf { it.removedAt == null }
            ?: return failure(ErrorCode.TEMPLATE_NOT_FOUND, command.templateId.value)
        command.draftIds.firstOrNull { it !in prepared }?.let { return failure(ErrorCode.DRAFT_NOT_FOUND, it.value) }
        val drafts = command.draftIds.map { id ->
            val old = prepared.getValue(id)
            old.session.close()
            draft(id, template, old.videoFile, old.moveTarget)
        }
        return UseCaseResult.Success(drafts)
    }

    /** Evaluates [template] for [file], gives it the template's next slot and keeps its session (DEC Q56, Q58). */
    private fun draft(id: DraftId, template: Template, file: String, moveTarget: String?): VideoDraft {
        val evaluated = evaluator.evaluate(template, file)
        val publishAt = if (template.publishes) schedules.getOrPut(template.id) { scheduleOf(template) }.next() else null
        prepared[id] = Prepared(template, file, moveTarget, evaluated.session, publishAt != null)
        return VideoDraft(
            id, file, template.accountId, template.id.takeIf { it != Template.EMPTY_ID },
            evaluated.details.copy(publishAt = publishAt), template.notifications, moveTarget, duplicate(file),
        )
    }

    override fun confirm(caller: CallerContext, drafts: List<ConfirmDraft>): UseCaseResult<List<QueueEntryView>> {
        drafts.firstOrNull { it.draftId !in prepared }?.let { return failure(ErrorCode.DRAFT_NOT_FOUND, it.draftId.value) }
        val suggesting = linkedSetOf<TemplateId>()
        val queued = drafts.map { draft ->
            val kept = prepared.remove(draft.draftId)!!
            videos.addEvaluated(kept.template, kept.videoFile, draft.details, draft.notifications, kept.moveTarget, kept.session)
                .also { if (kept.slotted) suggesting += kept.template.id }
        }
        suggesting.forEach { templates.saveNextUploadSuggestion(it, schedules.getValue(it).suggestion()) }
        endSessionWhenEmpty()
        return UseCaseResult.Success(queued.map { it.toView() })
    }

    override fun discard(caller: CallerContext, draftIds: List<DraftId>): UseCaseResult<Unit> {
        draftIds.forEach { prepared.remove(it)?.session?.close() }
        endSessionWhenEmpty()
        return UseCaseResult.Success(Unit)
    }
}
