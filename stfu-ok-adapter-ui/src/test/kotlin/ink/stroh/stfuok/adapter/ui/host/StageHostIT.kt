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

    /** KB4 P1: it opens maximized; un-maximized it has the initial size, limited to the screen. */
    @Test
    fun theStageOpensMaximizedAndRestoresToItsInitialSize() {
        val stage = show()
        // JavaFX reports the Stage maximized also where the window system cannot (seen in CI run 52162094683 under
        // Xvfb without a window manager), so its own state is checked: the request, as on Windows and macOS.
        waitUntil { stage.isMaximized }
        val maximized = FxThread.run { stage.isMaximized }

        val usable = FxThread.run { Screen.getPrimary().visualBounds }
        val initial = initialBounds(1024.0, 720.0, usable)
        FxThread.run { stage.isMaximized = false }
        waitUntil { stage.width <= initial.width + 1 }

        assertEquals(true, maximized, "opened maximized")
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

            // On X11 the window system may add its title bar to the requested height, depending on timing (DEC R2; seen
            // under KWin: 800 x 628 once in five runs); the exact request is checked headless (StageHostFrameTest).
            val size = FxThread.run { listOf(stage.width, stage.height) }
            assertTrue(size[0] <= 800.0 && size[1] <= 600.0 + TITLE_BAR, "$size does not fit inside 800 x 600 and a title bar")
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

    private companion object {
        /** The most a title bar adds to a window's height (KWin: 28). */
        const val TITLE_BAR = 40.0
    }

    /**
     * BUG5 test 6 (BUG5a P1): a window taller than the screen (the settings at 100 %) opens inside the usable area of
     * its screen, its title bar included, on a real window system.
     */
    @Test
    fun aWindowTallerThanTheScreenOpensInsideItsUsableArea() {
        val windows = javafx.collections.FXCollections.observableArrayList<javafx.stage.Window>()
        val usable = FxThread.run { Screen.getPrimary().visualBounds }
        val stage = FxThread.run {
            ink.stroh.stfuok.keys.FitToScreen.install(windows)
            Stage().apply {
                scene = javafx.scene.Scene(javafx.scene.layout.Region().apply { setPrefSize(usable.width / 2, usable.height + 300.0) })
                x = usable.minX + 20.0
                y = usable.minY + 20.0
                windows += this
                show()
            }
        }
        try {
            waitUntil { stage.height <= usable.height + 1 }
            // A window manager may add its frame a moment later (DEC R2), so up to 40 pixels are allowed.
            val bounds = FxThread.run { listOf(stage.x, stage.y, stage.height) }

            assertTrue(bounds[1] >= usable.minY - 1, "top ${bounds[1]} above the usable area $usable")
            assertTrue(bounds[2] <= usable.height + 40, "height ${bounds[2]} taller than the usable area $usable")
        } finally {
            FxThread.run { stage.close() }
        }
    }
}
