package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.EventPort
import ink.stroh.stfuok.core.port.inbound.EventSubscriber
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.Subscription
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import java.time.Clock
import java.time.Duration
import java.time.Instant

/** What use cases use to announce changes. */
interface EventPublisher {
    fun publish(type: EventType, entityId: String, accountId: AccountId?, data: Map<String, String> = emptyMap())
}

/**
 * In-process event bus: the use cases publish, inbound adapters subscribe.
 * Publishing is serialized, so every subscriber gets the events of an entity
 * in sequence order, from any number of publishing threads. Subscribers are
 * called on the publishing thread and must hand work off quickly (the
 * desktop UI moves it to the JavaFX thread).
 */
class EventBus(private val clock: Clock) : EventPort, EventPublisher {

    private val registrations = mutableListOf<Registration>()
    private val latest = linkedMapOf<String, Event>()

    @Synchronized
    override fun subscribe(caller: CallerContext, progressInterval: Duration, subscriber: EventSubscriber): UseCaseResult<Subscription> {
        val registration = Registration(subscriber, progressInterval)
        registrations += registration
        return UseCaseResult.Success(Subscription { unsubscribe(registration) })
    }

    @Synchronized
    private fun unsubscribe(registration: Registration) {
        registrations -= registration
    }

    @Synchronized
    override fun snapshot(caller: CallerContext): UseCaseResult<List<Event>> = UseCaseResult.Success(latest.values.toList())

    @Synchronized
    override fun publish(type: EventType, entityId: String, accountId: AccountId?, data: Map<String, String>) {
        val sequence = (latest[entityId]?.sequence ?: 0) + 1
        val event = Event(type, entityId, accountId, sequence, clock.instant(), data)
        latest[entityId] = event
        registrations.forEach { it.deliver(event) }
    }

    private class Registration(private val subscriber: EventSubscriber, private val progressInterval: Duration) {
        private val lastProgressDelivery = mutableMapOf<String, Instant>()

        fun deliver(event: Event) {
            if (event.type.progress) {
                val last = lastProgressDelivery[event.entityId]
                if (last != null && event.timestamp < last.plus(progressInterval)) return
                lastProgressDelivery[event.entityId] = event.timestamp
            }
            subscriber.onEvent(event)
        }
    }
}
