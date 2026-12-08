package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.ResumeData
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertFalse

class ResumeDataTest {

    /** spec/05: the resume handle must never be logged. */
    @Test
    fun theResumeHandleIsNotPartOfTheText() {
        val data = ResumeData("handle-123", 10, 100, Instant.EPOCH, Instant.EPOCH)

        assertFalse("handle-123" in data.toString())
    }
}
