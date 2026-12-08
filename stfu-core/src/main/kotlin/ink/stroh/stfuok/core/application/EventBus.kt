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

/** In-process event bus: the use cases publish, inbound adapters subscribe. */
class EventBus(private val clock: Clock) : EventPort, EventPublisher {

    private val subscribers = mutableListOf<EventSubscriber>()

    override fun subscribe(subscriber: EventSubscriber): Subscription {
        subscribers += subscriber
        return Subscription { }
    }

    override fun publish(type: EventType, entityId: String, accountId: AccountId?, data: Map<String, String>) {
        val event = Event(type, entityId, accountId, 1, clock.instant(), data)
        subscribers.forEach { it.onEvent(event) }
    }
}
