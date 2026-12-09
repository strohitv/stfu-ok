package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.ArchiveService
import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.UploadRoutine
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.QueueEntryId
import kotlin.test.Test
import kotlin.test.assertEquals

/** ADD 5 and analysis/04: the upload routine runs each job as a pipeline of steps with retry. */
class UploadRoutineTest {

    private val fs = InMemoryFileSystem()
    private val queue = InMemoryQueueRepository()
    private val archive = InMemoryArchiveRepository()
    private val clock = MutableClock()
    private val events = EventBus(clock)
    private val scheduler = ManualScheduler(clock)
    private val uploads = FakeUploadPort()
    private val random = FixedRandom(17)
    private val routine = UploadRoutine(queue, uploads, fs, scheduler, clock, random, events, ArchiveService(queue, archive, events, clock))

    @Test
    fun startingRunsTheVideoStepOfTheFirstJob() {
        val entry = queued("/videos/a.mp4")
        queued("/videos/b.mp4")

        routine.start()

        assertEquals(listOf("VIDEO /videos/a.mp4 account-a"), requests())
        assertEquals(JobState.RUNNING, state(entry.id))
    }

    private fun queued(file: String, account: AccountId = TestAccounts.A.id): QueueEntry {
        fs.file(file)
        return queue.add(QueueEntry(account, null, file))
    }

    private fun requests() = uploads.requests.map { "${it.step} ${it.videoFile} ${it.accountId.value}" }

    private fun state(id: QueueEntryId) = queue.find(id)!!.state
}
