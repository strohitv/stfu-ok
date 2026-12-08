package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.EventPort
import ink.stroh.stfuok.core.port.inbound.EventSubscriber
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.Subscription
import java.time.Clock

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

    private val subscribers = mutableListOf<EventSubscriber>()
    private val latest = linkedMapOf<String, Event>()

    @Synchronized
    override fun subscribe(subscriber: EventSubscriber): Subscription {
        subscribers += subscriber
        return Subscription { unsubscribe(subscriber) }
    }

    @Synchronized
    private fun unsubscribe(subscriber: EventSubscriber) {
        subscribers -= subscriber
    }

    @Synchronized
    override fun snapshot(): List<Event> = latest.values.toList()

    @Synchronized
    override fun publish(type: EventType, entityId: String, accountId: AccountId?, data: Map<String, String>) {
        val sequence = (latest[entityId]?.sequence ?: 0) + 1
        val event = Event(type, entityId, accountId, sequence, clock.instant(), data)
        latest[entityId] = event
        subscribers.forEach { it.onEvent(event) }
    }
}
