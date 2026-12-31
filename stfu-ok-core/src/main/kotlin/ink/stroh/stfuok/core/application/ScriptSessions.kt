package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.outbound.ScriptSession
import ink.stroh.stfuok.core.port.outbound.TemplateRepository

/**
 * The script session of each queued video, kept until its cleanup or until the entry leaves the queue
 * (DEC Q39e, SC13). C12 triggers the cleanup after a successful upload.
 */
class ScriptSessions(
    private val evaluator: TemplateEvaluator,
    private val templates: TemplateRepository,
    events: EventBus,
) {
    private val sessions = mutableMapOf<QueueEntryId, ScriptSession>()

    init {
        events.subscribe(CallerContext.LOCAL_DESKTOP) { event ->
            if (event.type == EventType.QUEUE_ENTRY_REMOVED) event.queueEntryId()?.let { sessions.remove(it)?.close() }
        }
    }

    fun keep(entryId: QueueEntryId, session: ScriptSession) {
        sessions[entryId] = session
    }

    /** Runs the cleanup script of [entry]'s template on its session and closes it. */
    fun cleanup(entry: QueueEntry) {
        val template = entry.templateId?.let(templates::find) ?: Template.empty(entry.accountId)
        val session = sessions.remove(entry.id) ?: evaluator.evaluate(template, entry.videoFile).session
        evaluator.cleanup(template, session)
        session.close()
    }
}
