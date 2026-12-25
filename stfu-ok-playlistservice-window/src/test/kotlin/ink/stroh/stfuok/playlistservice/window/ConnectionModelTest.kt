package ink.stroh.stfuok.playlistservice.window

import ink.stroh.stfuok.playlistservice.testkit.FakePlaylistServiceClient
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** PS7a items 8-10, P5: the status line. */
class ConnectionModelTest {
    private val fake = FakePlaylistServiceClient(version = "1.2.3")
    private val worker = QueueExecutor()
    private val fx = QueueExecutor()
    private val model = ConnectionModel(fake, "pi.local", WindowTexts(Locale.GERMAN), worker, fx)

    @Test
    fun openingConnectsAndShowsAddressVersionAndState() {
        model.connect()

        assertEquals("Verbinde ...", model.state.get())
        assertFalse(model.connected.get())
        settle(worker, fx)
        assertEquals("pi.local", model.address)
        assertEquals("Version 1.2.3", model.version.get())
        assertEquals("Verbunden", model.state.get())
        assertTrue(model.connected.get())
    }
}
