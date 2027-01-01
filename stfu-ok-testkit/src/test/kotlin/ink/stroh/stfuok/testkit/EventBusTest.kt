package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.EventType.UPLOAD_PROGRESS
import ink.stroh.stfuok.core.port.inbound.EventType.WATCH_PATH_ADDED
import ink.stroh.stfuok.testkit.TestAccounts.A
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals

class EventBusTest {

    private val caller = CallerContext.LOCAL_DESKTOP
    private val clock = MutableClock()
    private val bus = EventBus(clock)

    @Test
    fun deliversAPublishedEventToEverySubscriber() {
        val first = mutableListOf<Event>()
        val second = mutableListOf<Event>()
        bus.subscribe(caller) { first += it }
        bus.subscribe(caller) { second += it }

        bus.publish(WATCH_PATH_ADDED, "watchPath:1", A.id, mapOf("directory" to "/videos"))

        val expected = Event(WATCH_PATH_ADDED, "watchPath:1", A.id, 1, clock.instant(), mapOf("directory" to "/videos"))
        assertEquals(listOf(expected), first)
        assertEquals(listOf(expected), second)
    }

    @Test
    fun numbersTheEventsOfEachEntityInPublishingOrder() {
        val received = mutableListOf<Event>()
        bus.subscribe(caller) { received += it }

        bus.publish(WATCH_PATH_ADDED, "watchPath:1", A.id)
        bus.publish(WATCH_PATH_ADDED, "watchPath:2", A.id)
        bus.publish(WATCH_PATH_ADDED, "watchPath:1", A.id)

        assertEquals(listOf("watchPath:1#1", "watchPath:2#1", "watchPath:1#2"), received.map { "${it.entityId}#${it.sequence}" })
    }

    @Test
    fun aClosedSubscriptionReceivesNoFurtherEvents() {
        val received = mutableListOf<Event>()
        val subscription = bus.subscribe(caller) { received += it }.orFail()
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

        assertEquals(listOf("watchPath:1#2", "watchPath:2#1"), bus.snapshot(caller).orFail().map { "${it.entityId}#${it.sequence}" })
    }

    @Test
    fun aThrottledSubscriberGetsAtMostOneProgressEventPerInterval() {
        val received = mutableListOf<Event>()
        bus.subscribe(caller, Duration.ofSeconds(1)) { received += it }

        bus.publish(UPLOAD_PROGRESS, "queueEntry:1", A.id, mapOf("percent" to "10"))
        clock.advance(Duration.ofMillis(500))
        bus.publish(UPLOAD_PROGRESS, "queueEntry:1", A.id, mapOf("percent" to "20"))
        clock.advance(Duration.ofMillis(500))
        bus.publish(UPLOAD_PROGRESS, "queueEntry:1", A.id, mapOf("percent" to "30"))

        assertEquals(listOf("10", "30"), received.map { it.data["percent"] })
    }

    @Test
    fun throttlingNeverDropsEventsOtherThanProgress() {
        val received = mutableListOf<Event>()
        bus.subscribe(caller, Duration.ofSeconds(1)) { received += it }

        bus.publish(UPLOAD_PROGRESS, "queueEntry:1", A.id)
        bus.publish(WATCH_PATH_ADDED, "watchPath:1", A.id)
        bus.publish(WATCH_PATH_ADDED, "watchPath:2", A.id)

        assertEquals(listOf("queueEntry:1", "watchPath:1", "watchPath:2"), received.map { it.entityId })
    }

    @Test
    fun throttlingCountsEachEntitySeparately() {
        val received = mutableListOf<Event>()
        bus.subscribe(caller, Duration.ofSeconds(1)) { received += it }

        bus.publish(UPLOAD_PROGRESS, "queueEntry:1", A.id)
        bus.publish(UPLOAD_PROGRESS, "queueEntry:2", A.id)

        assertEquals(listOf("queueEntry:1", "queueEntry:2"), received.map { it.entityId })
    }
}
