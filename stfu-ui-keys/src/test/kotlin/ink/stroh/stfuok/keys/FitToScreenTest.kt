package ink.stroh.stfuok.keys

import javafx.collections.FXCollections
import javafx.geometry.Rectangle2D
import javafx.scene.Scene
import javafx.scene.control.DialogPane
import javafx.scene.layout.Region
import javafx.stage.Stage
import javafx.stage.Window
import kotlin.test.Test
import kotlin.test.assertEquals

/** BUG5a (docs/test-lists/BUG5.md P1): no window opens larger than the usable area of its screen. */
class FitToScreenTest {
    /** A 1280 x 1024 screen at 200 %, without the taskbar. */
    private val area = Rectangle2D(0.0, 0.0, 640.0, 512.0)

    private fun content(width: Double, height: Double) = Region().apply { setPrefSize(width, height) }

    /** BUG5 test 1: the settings window was taller than the screen even at 100 %. */
    @Test
    fun aWindowLargerThanTheAreaIsMadeAsLargeAsTheArea() {
        val size = FxThread.run {
            val windows = FXCollections.observableArrayList<Window>()
            FitToScreen.install(windows) { area }
            val stage = Stage().apply { scene = Scene(content(900.0, 800.0)) }
            windows += stage
            stage.show()
            try {
                stage.width to stage.height
            } finally {
                stage.close()
            }
        }

        assertEquals(640.0 to 512.0, size)
    }

    /** BUG5 test 2: the title bar of the shortcuts window was above the screen and could not be reached. */
    @Test
    fun aWindowPartlyOffTheAreaIsMovedOntoIt() {
        val shifted = Rectangle2D(100.0, 50.0, 640.0, 512.0)
        val place = FxThread.run {
            val windows = FXCollections.observableArrayList<Window>()
            FitToScreen.install(windows) { shifted }
            val above = Stage().apply { scene = Scene(content(300.0, 200.0)); x = 20.0; y = -30.0 }
            val below = Stage().apply { scene = Scene(content(300.0, 200.0)); x = 600.0; y = 500.0 }
            windows += listOf(above, below)
            listOf(above, below).forEach(Stage::show)
            try {
                listOf(above, below).map { listOf(it.x, it.y) }
            } finally {
                listOf(above, below).forEach(Stage::close)
            }
        }

        assertEquals(listOf(listOf(100.0, 50.0), listOf(440.0, 362.0)), place)
    }

    /** BUG5 test 3. */
    @Test
    fun aWindowThatFitsKeepsItsSizeAndPlace() {
        val bounds = FxThread.run {
            val windows = FXCollections.observableArrayList<Window>()
            FitToScreen.install(windows) { area }
            val stage = Stage().apply { scene = Scene(content(300.0, 200.0)); x = 40.0; y = 30.0 }
            windows += stage
            stage.show()
            try {
                listOf(stage.x, stage.y, stage.width, stage.height)
            } finally {
                stage.close()
            }
        }

        assertEquals(listOf(40.0, 30.0, 300.0, 200.0), bounds)
    }

    /** BUG5 test 4: a window open before the install and one opened later are both covered. */
    @Test
    fun windowsOpenBeforeAndOpenedLaterAreCovered() {
        val sizes = FxThread.run {
            val earlier = Stage().apply { scene = Scene(content(900.0, 800.0)) }
            val windows = FXCollections.observableArrayList<Window>(earlier)
            FitToScreen.install(windows) { area }
            val later = Stage().apply { scene = Scene(content(900.0, 800.0)) }
            windows += later
            listOf(earlier, later).forEach(Stage::show)
            try {
                listOf(earlier, later).map { it.width to it.height }
            } finally {
                listOf(earlier, later).forEach(Stage::close)
            }
        }

        assertEquals(listOf(640.0 to 512.0, 640.0 to 512.0), sizes)
    }

    /** BUG5 test 5, P1: a dialog's pane sizes itself; it is left alone. */
    @Test
    fun aDialogIsLeftAlone() {
        val size = FxThread.run {
            val windows = FXCollections.observableArrayList<Window>()
            FitToScreen.install(windows) { area }
            val stage = Stage().apply { scene = Scene(DialogPane().apply { setPrefSize(900.0, 800.0) }) }
            windows += stage
            stage.show()
            try {
                stage.width to stage.height
            } finally {
                stage.close()
            }
        }

        assertEquals(900.0 to 800.0, size)
    }
}
