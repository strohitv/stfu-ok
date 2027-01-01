package ink.stroh.stfuok.keys

import javafx.application.Platform
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** AC2c test 6: a window of its own starts JavaFX when it does not run yet, and hiding the only window never ends it. */
class FxStartTest {
    private val calls = mutableListOf<String>()

    @Test
    fun whenJavaFxDoesNotRunItIsStartedWithTheWorkAndImplicitExitOff() {
        val start = FxStart({ work -> calls += "startup"; work.run() }, { work -> calls += "later"; work.run() }, { calls += "implicit exit $it" })

        start.run { calls += "work" }

        assertEquals(listOf("implicit exit false", "startup", "work"), calls)
    }

    @Test
    fun whenJavaFxRunsTheWorkIsHandedToItsThread() {
        val start = FxStart({ throw IllegalStateException("Toolkit already initialized") }, { work -> calls += "later"; work.run() }, { calls += "implicit exit $it" })

        start.run { calls += "work" }

        assertEquals(listOf("implicit exit false", "later", "work"), calls)
    }

    @Test
    fun theRealOneRunsTheWorkOnTheJavaFxThreadAndTurnsImplicitExitOff() {
        FxThread.run { }
        val done = java.util.concurrent.CompletableFuture<Boolean>()

        FxStart().run { done.complete(Platform.isFxApplicationThread()) }

        assertEquals(true, done.get(10, java.util.concurrent.TimeUnit.SECONDS))
        assertFalse(Platform.isImplicitExit())
    }
}
