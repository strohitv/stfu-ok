package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.EventType.WATCH_PATH_ADDED
import ink.stroh.stfuok.testkit.TestAccounts.A
import kotlin.test.Test
import kotlin.test.assertEquals

class EventBusTest {

    private val clock = MutableClock()
    private val bus = EventBus(clock)

    @Test
    fun deliversAPublishedEventToEverySubscriber() {
        val first = mutableListOf<Event>()
        val second = mutableListOf<Event>()
        bus.subscribe { first += it }
        bus.subscribe { second += it }

        bus.publish(WATCH_PATH_ADDED, "watchPath:1", A.id, mapOf("directory" to "/videos"))

        val expected = Event(WATCH_PATH_ADDED, "watchPath:1", A.id, 1, clock.instant(), mapOf("directory" to "/videos"))
        assertEquals(listOf(expected), first)
        assertEquals(listOf(expected), second)
    }

    @Test
    fun numbersTheEventsOfEachEntityInPublishingOrder() {
        val received = mutableListOf<Event>()
        bus.subscribe { received += it }

        bus.publish(WATCH_PATH_ADDED, "watchPath:1", A.id)
        bus.publish(WATCH_PATH_ADDED, "watchPath:2", A.id)
        bus.publish(WATCH_PATH_ADDED, "watchPath:1", A.id)

        assertEquals(listOf("watchPath:1#1", "watchPath:2#1", "watchPath:1#2"), received.map { "${it.entityId}#${it.sequence}" })
    }

    @Test
    fun aClosedSubscriptionReceivesNoFurtherEvents() {
        val received = mutableListOf<Event>()
        val subscription = bus.subscribe { received += it }
        bus.publish(WATCH_PATH_ADDED, "watchPath:1", A.id)

        subscription.close()
        bus.publish(WATCH_PATH_ADDED, "watchPath:2", A.id)

        assertEquals(listOf("watchPath:1"), received.map { it.entityId })
    }

    @Test
    fun theSnapshotHoldsTheLatestEventOfEachEntity() {
        bus.publish(WATCH_PATH_ADDED, "watchPath:1", A.id)
        bus.publish(WATCH_PATH_ADDED, "watchPath:2", A.id)
        bus.publish(WATCH_PATH_ADDED, "watchPath:1", A.id)

        assertEquals(listOf("watchPath:1#2", "watchPath:2#1"), bus.snapshot().map { "${it.entityId}#${it.sequence}" })
    }
}
