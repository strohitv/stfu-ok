package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.outbound.QueueRepository

/** Puts a video on the queue for a template; the queue port and the AutoUploader both go through here. */
class VideoQueuing(
    private val queue: QueueRepository,
    private val events: EventPublisher,
) {
    fun add(template: Template, videoFile: String): QueueEntry {
        val added = queue.add(QueueEntry.forTemplate(template, videoFile))
        events.publishQueueEntry(EventType.QUEUE_ENTRY_ADDED, added)
        return added
    }
}
