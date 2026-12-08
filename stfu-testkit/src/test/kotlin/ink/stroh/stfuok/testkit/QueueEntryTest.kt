package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.ResumeData
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.testkit.TestAccounts.B
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class QueueEntryTest {

    @Test
    fun aNewQueueEntryBelongsToTheAccountOfItsTemplate() {
        val template = Template(TemplateId(7), B.id)

        val entry = QueueEntry.forTemplate(template, "/videos/clip.mp4")

        assertEquals(B.id, entry.accountId)
    }

    /** DEC Q24c: no template means the empty default template; it is never stored as a template id. */
    @Test
    fun anEntryForTheEmptyTemplateHasNoTemplateButItsAccount() {
        val entry = QueueEntry.forTemplate(Template.empty(B.id), "/videos/clip.mp4")

        assertEquals(listOf(null, B.id), listOf(entry.templateId, entry.accountId))
    }

    @Test
    fun aNewQueueEntryWaitsUnskippedForItsUpload() {
        val entry = QueueEntry.forTemplate(Template(TemplateId(7), B.id), "/videos/clip.mp4")

        assertEquals(JobState.NOT_STARTED, entry.state)
        assertFalse(entry.skipped)
    }

    /** Fixes R5 of analysis/04: jobs saved while busy blocked the single upload slot after a restart. */
    @Test
    fun aBusyEntryCanResumeAfterARestartWithItsResumeData() {
        for (state in listOf(JobState.RUNNING, JobState.BROKE, JobState.QUOTA_REACHED)) {
            val entry = entry(state).copy(resumeData = resumeData)

            assertEquals(entry.copy(state = JobState.INTERRUPTED), entry.afterRestart(), "$state")
        }
    }

    @Test
    fun anEntryThatWasNotBusyKeepsItsStateAfterARestart() {
        val notBusy = JobState.entries - listOf(JobState.RUNNING, JobState.BROKE, JobState.QUOTA_REACHED)
        for (state in notBusy) {
            val entry = entry(state).copy(resumeData = resumeData)

            assertEquals(entry, entry.afterRestart(), "$state")
        }
    }

    /** The upload routine (C7) takes only these; a skipped entry is never offered. */
    @Test
    fun onlyANotStartedOrInterruptedEntryThatIsNotSkippedIsReadyForUpload() {
        val ready = setOf(JobState.NOT_STARTED, JobState.INTERRUPTED)

        assertEquals(ready, JobState.entries.filter { entry(it).readyForUpload }.toSet())
        assertEquals(emptySet(), JobState.entries.filter { entry(it).copy(skipped = true).readyForUpload }.toSet())
    }

    private val resumeData = ResumeData("handle", 10, 100, Instant.EPOCH, Instant.EPOCH)

    private fun entry(state: JobState) =
        QueueEntry.forTemplate(Template(TemplateId(7), B.id), "/videos/clip.mp4").copy(state = state)
}
