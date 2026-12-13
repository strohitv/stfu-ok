package ink.stroh.stfuok.adapter.ui.fx

import javafx.application.Platform
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals

/** Results of background work (core events, uploads, scripts, watching) reach JavaFX objects only on its thread. */
class FxExecutorTest {
    @Test
    fun aTaskFromAnotherThreadRunsOnTheJavaFxThread() {
        FxThread.run { }
        val ranOnFx = CompletableFuture<Boolean>()

        Thread { FxExecutor().execute { ranOnFx.complete(Platform.isFxApplicationThread()) } }.start()

        assertEquals(true, ranOnFx.get(10, TimeUnit.SECONDS))
    }
}
