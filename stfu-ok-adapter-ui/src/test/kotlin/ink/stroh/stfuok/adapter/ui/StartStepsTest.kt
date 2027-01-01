package ink.stroh.stfuok.adapter.ui

import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC W3, X5: release notes and the update check run with the first main view only, not again after a language switch. */
class StartStepsTest {
    @Test
    fun theStepsRunOnlyOnce() {
        var runs = 0
        val steps = StartSteps { runs++ }

        steps.run(null)
        steps.run(null)

        assertEquals(1, runs)
    }
}
