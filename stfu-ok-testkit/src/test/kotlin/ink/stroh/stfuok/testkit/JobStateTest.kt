package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.JobState
import kotlin.test.Test
import kotlin.test.assertEquals

class JobStateTest {

    /** The states of the old app (without the unused Initializing) plus INTERRUPTED for resume; stored and shown, never rename. */
    @Test
    fun jobStatesAreStable() {
        assertEquals(
            listOf(
                "NOT_STARTED", "RUNNING", "PAUSED", "BROKE", "QUOTA_REACHED",
                "SUCCESSFUL", "ERROR", "CANCELED", "INTERRUPTED",
            ),
            JobState.entries.map { it.name },
        )
    }
}
