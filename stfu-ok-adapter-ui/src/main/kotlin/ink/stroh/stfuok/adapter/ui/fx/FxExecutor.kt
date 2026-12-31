package ink.stroh.stfuok.adapter.ui.fx

import javafx.application.Platform
import java.util.concurrent.Executor

/**
 * Hands work to the JavaFX Application Thread (spec/04). Core events arrive on the core executor and adapter
 * callbacks on their own threads; the UI applies them to its view models only through this executor.
 */
class FxExecutor : Executor {
    override fun execute(task: Runnable) = Platform.runLater(task)
}
