package ink.stroh.stfuok.playlistservice.control

import javafx.application.Platform
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

/** Test helper: starts the JavaFX toolkit once per JVM (headless in unit tests) and runs code on its thread. */
object FxThread {
    /** Not in the class initializer: the startup callback runs on the FX thread and would wait for it. */
    private val toolkit by lazy {
        val started = CompletableFuture<Unit>()
        try {
            Platform.startup { started.complete(Unit) }
        } catch (_: IllegalStateException) {
            started.complete(Unit)
        }
        Platform.setImplicitExit(false)
        started.get(10, TimeUnit.SECONDS)
    }

    fun <T> run(block: () -> T): T {
        toolkit
        val result = CompletableFuture<T>()
        Platform.runLater {
            try {
                result.complete(block())
            } catch (e: Throwable) {
                result.completeExceptionally(e)
            }
        }
        return try {
            result.get(10, TimeUnit.SECONDS)
        } catch (e: java.util.concurrent.ExecutionException) {
            throw e.cause!!
        }
    }
}
