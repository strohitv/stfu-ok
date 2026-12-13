package ink.stroh.stfuok.adapter.ui.host

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import javafx.scene.Parent
import javafx.scene.layout.StackPane
import java.awt.event.WindowEvent
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import javax.swing.SwingUtilities
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** The real Swing window with its JFXPanel (DEC Q138); needs a display (xvfb-run on Linux CI). */
class SwingHostIT {
    private val frame = SwingHostFrame()
    private val loaded = CompletableFuture<Parent>()
    private var closeRequests = 0

    @AfterTest
    fun release() {
        frame.dispose()
        SwingUtilities.invokeAndWait { }
    }

    private fun show() {
        frame.show("stfu-ok test", { StackPane().also { loaded.complete(it) } }) { closeRequests++ }
        // The first JFXPanel runs a nested Swing event loop while JavaFX starts, so wait for the content instead.
        loaded.get(10, TimeUnit.SECONDS)
    }

    @Test
    fun showOpensAVisibleWindowWithTheTitleAndTheJavaFxContent() {
        show()

        val window = frame.window!!
        assertTrue(window.isVisible)
        assertEquals("stfu-ok test", window.title)
        assertSame(loaded.get(), FxThread.run { frame.panel!!.scene.root })
    }

    @Test
    fun aCloseRequestIsReportedAndLeavesClosingToTheApp() {
        show()
        val window = frame.window!!

        SwingUtilities.invokeAndWait { window.dispatchEvent(WindowEvent(window, WindowEvent.WINDOW_CLOSING)) }

        assertEquals(1, closeRequests)
        assertTrue(window.isDisplayable)
    }

    @Test
    fun disposeClosesTheWindow() {
        show()
        val window = frame.window!!

        frame.dispose()
        SwingUtilities.invokeAndWait { }

        assertFalse(window.isDisplayable)
    }
}
