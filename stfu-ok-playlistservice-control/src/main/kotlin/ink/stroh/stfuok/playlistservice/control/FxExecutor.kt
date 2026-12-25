package ink.stroh.stfuok.playlistservice.control

import javafx.application.Platform
import java.util.concurrent.Executor

/** The JavaFX thread. */
object FxExecutor : Executor {
    override fun execute(command: Runnable) = Platform.runLater(command)
}
