package ink.stroh.stfuok.adapter.ui.host

import ink.stroh.stfuok.adapter.ui.fx.FxThread
import javafx.geometry.Rectangle2D
import javafx.scene.layout.StackPane
import javafx.stage.Stage
import javafx.stage.WindowEvent
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** The main window as a JavaFX Stage (AC2c P1-P3), on JavaFX's headless platform. */
class StageHostFrameTest {
    private val usable = Rectangle2D(0.0, 0.0, 1920.0, 1040.0)
    private val shown = mutableListOf<String>()
    private val frame = StageHostFrame(onShown = { shown += it }, usableArea = { usable })
    private val content = StackPane()
    private var closeRequests = 0

    init {
        FxThread.run { }
    }

    @AfterTest
    fun release() {
        frame.dispose()
        FxThread.run { }
    }

    private fun show(host: StageHostFrame = frame): Stage {
        host.show("stfu-ok test", { content }) { closeRequests++ }
        return FxThread.run { host.stage!! }
    }

    @Test
    fun showOpensAStageWithTheTitleAndTheContent() {
        val stage = show()

        assertEquals(listOf(true, "stfu-ok test"), FxThread.run { listOf(stage.isShowing, stage.title) })
        assertSame(content, FxThread.run { stage.scene.root })
    }

    @Test
    fun aCloseRequestIsOnlyReportedAndTheStageStaysOpen() {
        val stage = show()

        FxThread.run { stage.fireEvent(WindowEvent(stage, WindowEvent.WINDOW_CLOSE_REQUEST)) }

        assertEquals(1, closeRequests)
        assertTrue(FxThread.run { stage.isShowing })
    }

    /** KB4 P1: maximized at the start. */
    @Test
    fun theStageStartsMaximized() {
        val stage = show()

        assertTrue(FxThread.run { stage.isMaximized })
    }

    /** DEC R1, AC2c P2: not maximized, it has the initial bounds on the usable area. */
    @Test
    fun notMaximizedItHasTheInitialBounds() {
        val small = StageHostFrame(usableArea = { Rectangle2D(0.0, 0.0, 800.0, 600.0) }, maximized = false)
        try {
            val stage = show(small)

            assertEquals(listOf(0.0, 0.0, 800.0, 600.0, false), FxThread.run { listOf(stage.x, stage.y, stage.width, stage.height, stage.isMaximized) })
        } finally {
            small.dispose()
        }
    }

    @Test
    fun hideHidesAndBringBackShowsItAgainUnMinimizedAndInFront() {
        val stage = show()

        frame.hide()
        val hidden = FxThread.run { stage.isShowing }
        FxThread.run { stage.isIconified = true }
        frame.bringBack()

        assertEquals(listOf(false, true, false), listOf(hidden) + FxThread.run { listOf(stage.isShowing, stage.isIconified) })
    }

    /** DEC X5: a language switch gives the same Stage a new title and new content. */
    @Test
    fun replaceGivesTheSameStageANewTitleAndContent() {
        val stage = show()
        val replaced = StackPane()

        frame.replace("stfu-ok neu") { replaced }

        assertEquals(listOf<Any>("stfu-ok neu", replaced, stage), FxThread.run { listOf(stage.title, stage.scene.root, frame.stage!!) })
    }

    @Test
    fun disposeClosesTheStage() {
        val stage = show()

        frame.dispose()

        assertEquals(listOf(false, null), FxThread.run { listOf(stage.isShowing, frame.stage) })
    }

    /** AC2b, AC2c P3: the taskbar progress gets the shown Stage's title, once, not again when it comes back. */
    @Test
    fun theShownTitleIsHandedOnOnce() {
        show()
        frame.hide()
        frame.bringBack()
        FxThread.run { }

        assertEquals(listOf("stfu-ok test"), shown)
    }
}
