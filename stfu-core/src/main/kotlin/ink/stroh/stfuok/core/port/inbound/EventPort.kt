package ink.stroh.stfuok.core.port.inbound

import ink.stroh.stfuok.core.domain.AccountId
import java.time.Instant

/** Types of events; progress events can be throttled per subscriber (spec/10 rule 9). Stable: never rename. */
enum class EventType(val progress: Boolean) {
    WATCH_PATH_ADDED(false),
    UPLOAD_PROGRESS(true),
}

/**
 * A self-contained event (spec/09 rule 3): its type, the entity it is about
 * ("<kind>:<id>"), the owning account if any, the sequence number of the
 * event within its entity, the time and plain data. Subscribers may run in
 * another process later, so nothing here refers to live objects.
 */
data class Event(
    val type: EventType,
    val entityId: String,
    val accountId: AccountId?,
    val sequence: Long,
    val timestamp: Instant,
    val data: Map<String, String>,
)

fun interface EventSubscriber {
    fun onEvent(event: Event)
}

fun interface Subscription {
    fun close()
}

/** Inbound port to follow events; several subscribers at the same time (spec/09 rule 3). */
interface EventPort {
    fun subscribe(subscriber: EventSubscriber): Subscription

    /**
     * Snapshot query for clients that connect late: the latest event of each
     * entity. Subscribe first, then take the snapshot, and skip events whose
     * sequence is not higher than the snapshot's for their entity.
     */
    fun snapshot(): List<Event>
}
