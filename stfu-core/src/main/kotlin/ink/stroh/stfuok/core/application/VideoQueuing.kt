package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.NotificationEvent
import ink.stroh.stfuok.core.domain.NotificationSettings
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import ink.stroh.stfuok.core.port.outbound.ScriptSession
import ink.stroh.stfuok.core.port.outbound.TemplateRepository
import ink.stroh.stfuok.core.port.outbound.WatchPathRepository
import java.time.Instant

/**
 * Puts a video on the queue for a template, with the details the template gives it (DEC Q33c); the queue port and
 * the AutoUploader both go through here. The video's script session is kept for its cleanup (DEC Q39e).
 */
class VideoQueuing(
    private val queue: QueueRepository,
    private val events: EventPublisher,
    private val evaluator: TemplateEvaluator,
    private val sessions: ScriptSessions,
    private val selector: TemplateSelector,
    private val watchPaths: WatchPathRepository,
    private val templates: TemplateRepository,
    private val notifications: NotificationService,
) {
    /** [directory] gives the "move after upload" target (DEC Q43); by default the nearest of the account's. */
    fun add(
        template: Template,
        videoFile: String,
        publishAt: Instant? = null,
        directory: WatchPath? = selector.closest(videoFile, watchPaths.findByAccount(template.accountId)),
    ): QueueEntry {
        val evaluated = evaluator.evaluate(template, videoFile)
        val details = evaluated.details.copy(publishAt = publishAt)
        val moveTarget = directory?.takeIf { it.moveAfterUpload }?.moveTarget
        return addEvaluated(template, videoFile, details, template.notifications, moveTarget, evaluated.session)
    }

    /** Queues a video whose template was evaluated already, keeping its [session] for the cleanup (DEC Q39e, Q56). */
    fun addEvaluated(
        template: Template,
        videoFile: String,
        details: VideoDetails,
        settings: NotificationSettings,
        moveTarget: String?,
        session: ScriptSession,
    ): QueueEntry {
        val added = queue.add(QueueEntry.forTemplate(template, videoFile).copy(details = details, moveTarget = moveTarget, notifications = settings))
        sessions.keep(added.id, session)
        events.publishQueueEntry(EventType.QUEUE_ENTRY_ADDED, added)
        notifications.notify(NotificationEvent.VIDEO_FOUND, added)
        return added
    }

    /** Queues a video with the template its path selects among the account's directories (QL13, DEC Q40). */
    fun addByPath(accountId: AccountId, videoFile: String): QueueEntry =
        add(selector.select(videoFile, watchPaths.findByAccount(accountId), accountId), videoFile)

    /**
     * Queues a video as it is, without applying a template (DEC Q40), and so without a cleanup script (DEC Q44);
     * its notification settings are its template's current ones (DEC Q49).
     */
    fun addWithoutTemplate(entry: QueueEntry): QueueEntry {
        val settings = entry.templateId?.let(templates::find)?.notifications ?: entry.notifications
        val added = queue.add(entry.copy(runsCleanup = false, notifications = settings))
        events.publishQueueEntry(EventType.QUEUE_ENTRY_ADDED, added)
        notifications.notify(NotificationEvent.VIDEO_FOUND, added)
        return added
    }
}
