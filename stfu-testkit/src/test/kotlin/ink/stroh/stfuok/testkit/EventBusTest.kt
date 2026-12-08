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
}
