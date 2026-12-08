package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.FileChange
import ink.stroh.stfuok.core.port.outbound.DirectoryListener
import ink.stroh.stfuok.core.port.outbound.WatchRegistration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FakeDirectoryChangeSourceTest {

    private val source = FakeDirectoryChangeSource()
    private val received = mutableListOf<String>()
    private val listener = object : DirectoryListener {
        override fun changed(change: FileChange) {
            received += change.toString()
        }

        override fun overflow() {
            received += "overflow"
        }

        override fun unavailable(reason: String) {
            received += "unavailable"
        }
    }

    @Test
    fun aWatchedDirectoryPassesItsChangesToTheListener() {
        val registration = source.watch("/videos", recursive = false, listener)

        source.send("/videos", FileChange.Created("/videos/a.mp4"))

        assertTrue(registration is WatchRegistration.Active)
        assertEquals(listOf("Created(path=/videos/a.mp4)"), received)
    }

    @Test
    fun aRefusedDirectoryFailsToRegisterAndGetsNothing() {
        source.refuse("/share", "network share")

        val registration = source.watch("/share", recursive = true, listener)
        source.send("/share", FileChange.Created("/share/a.mp4"))

        assertEquals(WatchRegistration.Failed("network share"), registration)
        assertEquals(emptyList(), received)
    }

    @Test
    fun aCancelledSubscriptionGetsNothingMore() {
        val registration = source.watch("/videos", recursive = false, listener) as WatchRegistration.Active

        registration.subscription.cancel()
        source.send("/videos", FileChange.Created("/videos/a.mp4"))

        assertEquals(emptyList(), received)
        assertEquals(emptySet(), source.watched)
    }

    @Test
    fun overflowAndUnavailableSignalsReachTheListener() {
        source.watch("/videos", recursive = false, listener)

        source.overflow("/videos")
        source.unavailable("/videos")

        assertEquals(listOf("overflow", "unavailable"), received)
    }
}
