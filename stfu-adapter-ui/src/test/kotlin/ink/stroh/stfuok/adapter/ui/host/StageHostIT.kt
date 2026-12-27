package ink.stroh.stfuok.adapter.ui.host

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import javafx.geometry.Rectangle2D
import javafx.scene.layout.StackPane
import javafx.stage.Screen
import javafx.stage.Stage
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** The real main window as a JavaFX Stage (AC2c P8); needs a display (xvfb-run on Linux CI). */
class StageHostIT {
    private val shown = mutableListOf<String>()
    private val frame = StageHostFrame(onShown = { shown += it })
    private val content = StackPane()

    init {
        FxThread.run { }
    }

    @AfterTest
    fun release() {
        frame.dispose()
        FxThread.run { }
    }

    private fun show(host: StageHostFrame = frame): Stage {
        host.show("stfu-ok test", { content }) { }
        return FxThread.run { host.stage!! }
    }

    /** Lets the window system answer (a window manager resizes a moment later). */
    private fun waitUntil(condition: () -> Boolean) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
        while (!FxThread.run(condition) && System.nanoTime() < deadline) Thread.onSpinWait()
    }

    @Test
    fun showOpensAVisibleStageWithTheTitleAndTheContentAndHandsOnTheTitle() {
        val stage = show()

        assertEquals(listOf(true, "stfu-ok test"), FxThread.run { listOf(stage.isShowing, stage.title) })
        assertSame(content, FxThread.run { stage.scene.root })
        assertEquals(listOf("stfu-ok test"), shown)
    }

    /** KB4 P1: maximized where the system can; un-maximized it has the initial size, limited to the screen. */
    @Test
    fun theStageOpensMaximizedAndRestoresToItsInitialSize() {
        val stage = show()
        // Maximized wherever the window system can (CI's Xvfb has no window manager and cannot).
        val canMaximize = java.awt.Toolkit.getDefaultToolkit().isFrameStateSupported(java.awt.Frame.MAXIMIZED_BOTH)
        if (canMaximize) waitUntil { stage.isMaximized }
        val maximized = FxThread.run { stage.isMaximized }

        val usable = FxThread.run { Screen.getPrimary().visualBounds }
        val initial = initialBounds(1024.0, 720.0, usable)
        FxThread.run { stage.isMaximized = false }
        waitUntil { stage.width <= initial.width + 1 }

        assertEquals(canMaximize, maximized, "opened maximized")
        // A window manager may keep a margin when it restores a zoomed window (macOS CI kept 20 pixels), so: about 40.
        val size = FxThread.run { listOf(stage.width, stage.height) }
        assertTrue(size[0] in initial.width - 40..initial.width + 1 && size[1] in initial.height - 40..initial.height + 1, "$size is not about $initial")
    }

    /** On a small screen the app itself opens the window inside the usable area, not only the window manager. */
    @Test
    fun theInitialSizeIsLimitedToTheUsableScreenArea() {
        val small = StageHostFrame(usableArea = { Rectangle2D(0.0, 0.0, 800.0, 600.0) }, maximized = false)
        try {
            val stage = show(small)

            val size = FxThread.run { listOf(stage.width, stage.height) }
            assertTrue(size[0] <= 800.0 && size[1] <= 600.0, "$size does not fit inside 800 x 600")
        } finally {
            small.dispose()
            FxThread.run { }
        }
    }

    @Test
    fun disposeClosesTheStage() {
        val stage = show()

        frame.dispose()

        assertEquals(false, FxThread.run { stage.isShowing })
    }
}
