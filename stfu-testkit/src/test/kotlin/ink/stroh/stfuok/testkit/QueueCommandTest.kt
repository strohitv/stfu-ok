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

/** Commands on a single queue entry, derived from the job commands of the old app (analysis/04). */
class QueueCommandTest {

    @Test
    fun pauseStopsABusyEntryAndKeepsItsResumeData() {
        for (state in listOf(JobState.RUNNING, JobState.BROKE, JobState.QUOTA_REACHED)) {
            val entry = entry(state)

            assertEquals(entry.copy(state = JobState.PAUSED), entry.execute(QueueCommand.PAUSE), "$state")
        }
    }

    private val resumeData = ResumeData("handle", 10, 100, Instant.EPOCH, Instant.EPOCH)

    private fun entry(state: JobState, skipped: Boolean = false) =
        QueueEntry.forTemplate(Template(TemplateId(7), TestAccounts.A.id), "/videos/clip.mp4")
            .copy(state = state, skipped = skipped, resumeData = resumeData)
}
