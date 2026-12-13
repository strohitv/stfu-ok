package ink.stroh.stfuok.startup

import java.util.concurrent.ThreadFactory
import kotlin.test.Test
import kotlin.test.assertEquals

/** The main window opens when the app is ready (DEC Q134); closing it closes the app off the Swing thread. */
class DesktopUiStartTest {
    private var opened = 0
    private val events = mutableListOf<String>()
    private val threads = ThreadFactory { task -> events += "thread"; Thread { events += "exit"; task.run() } }

    private fun start(enabled: Boolean) = DesktopUiStart(enabled, { opened++ }, { events += "closed" }, threads)

    @Test
    fun theMainWindowOpensWhenTheAppIsReady() {
        start(enabled = true).ready()

        assertEquals(1, opened)
    }

    @Test
    fun noWindowOpensWhenTheDesktopUiIsDisabled() {
        start(enabled = false).ready()

        assertEquals(0, opened)
    }
}
