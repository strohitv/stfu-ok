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
}
