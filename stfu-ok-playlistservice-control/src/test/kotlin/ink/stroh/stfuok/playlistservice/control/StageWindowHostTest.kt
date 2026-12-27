package ink.stroh.stfuok.playlistservice.control

import javafx.scene.Scene
import javafx.scene.layout.StackPane
import javafx.stage.Stage
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** AC2c test 9, P5: the control program's window as a JavaFX Stage, on JavaFX's headless platform. */
class StageWindowHostTest {
    private val stage = FxThread.run { Stage().apply { scene = Scene(StackPane()) } }
    private val host = StageWindowHost(stage)

    @AfterTest
    fun release() = FxThread.run { stage.close() }

    @Test
    fun showShowsTheStageAlsoWhenMinimizedAndHideHidesIt() {
        FxThread.run { stage.isIconified = true }

        host.show()
        val shown = FxThread.run { listOf(stage.isShowing, stage.isIconified) }
        host.hide()

        assertEquals(listOf(true, false, false), shown + FxThread.run { stage.isShowing })
    }

    @Test
    fun toFrontLeavesTheShownStageShowing() {
        host.show()

        host.toFront()

        assertEquals(true, FxThread.run { stage.isShowing })
    }
}
