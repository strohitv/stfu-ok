package ink.stroh.stfuok.startup

import java.util.concurrent.ThreadFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/** The main window opens when the app is ready (DEC Q134); closing it closes the app off the Swing thread. */
class DesktopUiStartTest {
    private var opened = 0
    private val created = mutableListOf<Thread>()
    private var exitedOn: Thread? = null
    private val threads = ThreadFactory { task -> Thread(task).also { created += it } }

    private fun start(enabled: Boolean) = DesktopUiStart(enabled, { opened++ }, { exitedOn = Thread.currentThread() }, threads)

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

    @Test
    fun closingTheMainWindowClosesTheAppOnItsOwnThread() {
        start(enabled = true).closeRequested()

        val thread = created.single()
        thread.join(10_000)
        assertSame(thread, exitedOn)
    }
}
