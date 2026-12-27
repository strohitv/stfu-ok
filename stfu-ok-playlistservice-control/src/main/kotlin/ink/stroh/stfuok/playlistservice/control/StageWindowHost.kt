package ink.stroh.stfuok.playlistservice.control

import javafx.application.Platform
import javafx.stage.Stage

/** The program's window: a JavaFX Stage (DEC Q353 b, AC2c P5), so screen readers reach its content. */
class StageWindowHost(private val stage: Stage) : WindowHost {
    override fun show() = Platform.runLater {
        stage.show()
        stage.isIconified = false
    }

    override fun toFront() = Platform.runLater {
        stage.toFront()
        stage.requestFocus()
    }

    override fun hide() = Platform.runLater { stage.hide() }
}
