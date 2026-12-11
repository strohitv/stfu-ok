package ink.stroh.stfuok.adapter.script

import ink.stroh.stfuok.core.port.outbound.ScriptOutcome
import java.time.Duration
import java.util.concurrent.CompletableFuture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** DEC Q84: the machine's clock ends the wait for a script at its timeout. */
class RunTimerTest {

    @Test
    fun aRunThatDoesNotFinishInTimeGivesNoOutcome() {
        assertNull(RunTimer.REAL.await(CompletableFuture(), Duration.ofMillis(1)))
    }

    @Test
    fun aFinishedRunGivesItsOutcome() {
        val outcome = RunTimer.REAL.await(CompletableFuture.completedFuture(ScriptOutcome.Value("3")), Duration.ofMillis(1))

        assertEquals(ScriptOutcome.Value("3"), outcome)
    }
}
