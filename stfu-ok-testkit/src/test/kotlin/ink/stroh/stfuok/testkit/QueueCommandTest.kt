package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.QueueCommand
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.ResumeData
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Commands on a single queue entry, derived from the job commands of the old app (analysis/04). */
class QueueCommandTest {

    private val BUSY = listOf(JobState.RUNNING, JobState.BROKE, JobState.QUOTA_REACHED)

    @Test
    fun pauseStopsABusyEntryAndKeepsItsResumeData() {
        for (state in BUSY) {
            val entry = entry(state)

            assertEquals(entry.copy(state = JobState.PAUSED), entry.execute(QueueCommand.PAUSE), "$state")
        }
    }

    @Test
    fun pauseIsNotAllowedForAnEntryThatIsNotBusy() {
        assertNotAllowed(QueueCommand.PAUSE, JobState.entries - BUSY)
    }

    @Test
    fun continueLetsOnlyAPausedEntryResume() {
        val paused = entry(JobState.PAUSED)

        assertEquals(paused.copy(state = JobState.INTERRUPTED), paused.execute(QueueCommand.CONTINUE))
        assertNotAllowed(QueueCommand.CONTINUE, JobState.entries - JobState.PAUSED)
    }

    /** Like "Abbrechen" in the old app: the upload session is given up. */
    @Test
    fun cancelGivesUpAnUnfinishedEntryAndItsResumeData() {
        for (state in JobState.entries - listOf(JobState.SUCCESSFUL, JobState.CANCELED)) {
            val entry = entry(state)

            assertEquals(entry.copy(state = JobState.CANCELED, resumeData = null), entry.execute(QueueCommand.CANCEL), "$state")
        }
        assertNotAllowed(QueueCommand.CANCEL, listOf(JobState.SUCCESSFUL, JobState.CANCELED))
    }

    /** Like "Starten" in the old app: a failed entry starts again and resumes if it still can. */
    @Test
    fun retryStartsAFailedOrCanceledEntryAgainWithWhatIsLeftOfItsResumeData() {
        for (state in listOf(JobState.ERROR, JobState.CANCELED)) {
            val entry = entry(state)

            assertEquals(entry.copy(state = JobState.NOT_STARTED), entry.execute(QueueCommand.RETRY), "$state")
        }
        assertNotAllowed(QueueCommand.RETRY, JobState.entries - listOf(JobState.ERROR, JobState.CANCELED))
    }

    @Test
    fun skipMarksAnUnfinishedEntryToBeLeftOut() {
        for (state in JobState.entries - JobState.SUCCESSFUL) {
            val entry = entry(state)

            assertEquals(entry.copy(skipped = true), entry.execute(QueueCommand.SKIP), "$state")
        }
        assertNotAllowed(QueueCommand.SKIP, listOf(JobState.SUCCESSFUL))
    }

    @Test
    fun unskipTakesAnUnfinishedEntryBackIn() {
        for (state in JobState.entries - JobState.SUCCESSFUL) {
            val entry = entry(state, skipped = true)

            assertEquals(entry.copy(skipped = false), entry.execute(QueueCommand.UNSKIP), "$state")
        }
        assertNotAllowed(QueueCommand.UNSKIP, listOf(JobState.SUCCESSFUL))
    }

    /** Like "Zurücksetzen" in the old app: the entry starts from the beginning. */
    @Test
    fun resetStartsAnUnfinishedEntryFromTheBeginning() {
        for (state in JobState.entries - JobState.SUCCESSFUL) {
            val entry = entry(state)

            assertEquals(entry.copy(state = JobState.NOT_STARTED, resumeData = null), entry.execute(QueueCommand.RESET), "$state")
        }
        assertNotAllowed(QueueCommand.RESET, listOf(JobState.SUCCESSFUL))
    }

    private fun assertNotAllowed(command: QueueCommand, states: Collection<JobState>) {
        for (state in states) {
            assertNull(entry(state).execute(command), "$command in $state")
        }
    }

    private val resumeData = ResumeData("handle", 10, 100, Instant.EPOCH, Instant.EPOCH)

    private fun entry(state: JobState, skipped: Boolean = false) =
        QueueEntry.forTemplate(Template(TemplateId(7), TestAccounts.A.id), "/videos/clip.mp4")
            .copy(state = state, skipped = skipped, resumeData = resumeData)
}
