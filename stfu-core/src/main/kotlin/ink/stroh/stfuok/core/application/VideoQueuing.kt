package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.outbound.QueueRepository

/**
 * Puts a video on the queue for a template, with the details the template gives it (DEC Q33c); the queue port and
 * the AutoUploader both go through here. The video's script session is kept for its cleanup (DEC Q39e).
 */
class VideoQueuing(
    private val queue: QueueRepository,
    private val events: EventPublisher,
    private val evaluator: TemplateEvaluator,
    private val sessions: ScriptSessions,
) {
    fun add(template: Template, videoFile: String): QueueEntry {
        val evaluated = evaluator.evaluate(template, videoFile)
        val added = queue.add(QueueEntry.forTemplate(template, videoFile).copy(details = evaluated.details))
        sessions.keep(added.id, evaluated.session)
        events.publishQueueEntry(EventType.QUEUE_ENTRY_ADDED, added)
        return added
    }

    /** Queues a video as it is, without applying a template (DEC Q40). */
    fun addWithoutTemplate(entry: QueueEntry): QueueEntry {
        val added = queue.add(entry)
        events.publishQueueEntry(EventType.QUEUE_ENTRY_ADDED, added)
        return added
    }
}
