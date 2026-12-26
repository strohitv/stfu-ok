package ink.stroh.stfuok.adapter.ui.host

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import javafx.scene.Parent
import javafx.scene.layout.StackPane
import java.awt.GraphicsEnvironment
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
    private val shown = mutableListOf<java.awt.Window>()
    private val frame = SwingHostFrame(onShown = { shown += it })
    private val loaded = CompletableFuture<Parent>()
    private var closeRequests = 0

    init {
        // Keeps JavaFX running when a test disposes the last JFXPanel (implicit exit off), whatever the test order.
        FxThread.run { }
    }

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

    /** KB4 test 2, P1: the window opens maximized where the system can; un-maximized it has the initial size, limited to the screen. */
    @Test
    fun theWindowOpensMaximizedAndRestoresToItsInitialSize() {
        show()
        val window = frame.window!!
        val maximized = SwingUtilities.invokeAndWait { }.let { window.extendedState and java.awt.Frame.MAXIMIZED_BOTH == java.awt.Frame.MAXIMIZED_BOTH }

        SwingUtilities.invokeAndWait { window.extendedState = java.awt.Frame.NORMAL }
        // A window manager restores the size a moment later (CI's Xvfb has none and keeps it).
        val usable = GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
        val initial = java.awt.Dimension(minOf(1024, usable.width), minOf(720, usable.height))
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
        while (window.size.width > initial.width && System.nanoTime() < deadline) SwingUtilities.invokeAndWait { }

        // Maximized wherever the window system can (CI's Xvfb has no window manager and cannot).
        assertEquals(java.awt.Toolkit.getDefaultToolkit().isFrameStateSupported(java.awt.Frame.MAXIMIZED_BOTH), maximized, "opened maximized")
        // A window manager keeps a window inside the usable screen area (macOS CI: 1024 x 677) and may keep a margin to
        // its edges when it restores a zoomed window (macOS CI: 1004 x 657), so: the initial size, at most 40 less.
        val size = window.size
        assertTrue(size.width in initial.width - 40..initial.width && size.height in initial.height - 40..initial.height, "$size is not about $initial")
    }

    /** DEC X5: a language switch gives the window a new title and new content in the same scene. */
    @Test
    fun replaceChangesTheTitleAndTheContent() {
        show()
        val replaced = CompletableFuture<Parent>()

        frame.replace("stfu-ok new") { StackPane().also { replaced.complete(it) } }
        replaced.get(10, TimeUnit.SECONDS)
        SwingUtilities.invokeAndWait { }

        assertEquals("stfu-ok new", frame.window!!.title)
        assertSame(replaced.get(), FxThread.run { frame.panel!!.scene.root })
    }

    /** On a small screen the app itself opens the window inside the usable area, not only the window manager. */
    @Test
    fun theInitialSizeIsLimitedToTheUsableScreenArea() {
        // Not maximized: the limit is for the size the window has when it is not (KB4 starts it maximized).
        val small = SwingHostFrame(usableArea = { java.awt.Rectangle(0, 0, 800, 600) }, maximized = false)
        val content = CompletableFuture<Parent>()
        try {
            small.show("stfu-ok test", { StackPane().also { content.complete(it) } }) { }
            content.get(10, TimeUnit.SECONDS)

            // Not exactly 800 x 600: on X11 Java may keep its guessed frame border's content size (DEC R2, 790 x 598).
            val size = small.window!!.size
            assertTrue(size.width <= 800 && size.height <= 600, "$size does not fit inside 800 x 600")
        } finally {
            small.dispose()
            SwingUtilities.invokeAndWait { }
        }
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

    @Test
    fun theShownWindowIsHandedOnForTheTaskbarProgress() {
        show()

        assertEquals(listOf<java.awt.Window>(frame.window!!), shown)
    }

    /** FxScale is applied before the JavaFX panel exists; on Linux JavaFX gets Swing's scale (Windows, macOS: unset). */
    @Test
    fun onLinuxJavaFxGetsTheScaleOfSwing() {
        show()

        val awtScale = frame.window!!.graphicsConfiguration.defaultTransform.scaleX
        val expected = if (System.getProperty("os.name").startsWith("Linux")) awtScale.toString() else null
        assertEquals(expected, System.getProperty("glass.gtk.uiScale"))
    }
}
