package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.ArchiveService
import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.RunControlService
import ink.stroh.stfuok.core.application.UploadRoutine
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.RunState
import ink.stroh.stfuok.core.domain.RunStatus
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.StartQueue
import kotlin.test.Test
import kotlin.test.assertEquals

/** ADD 8, analysis/05 1.1, 3.1, 3.2, DEC Q47: run control. */
class RunControlServiceTest {

    private val caller = CallerContext.LOCAL_DESKTOP
    private val fs = InMemoryFileSystem()
    private val queue = InMemoryQueueRepository()
    private val archive = InMemoryArchiveRepository()
    private val clock = MutableClock()
    private val events = EventBus(clock)
    private val scheduler = ManualScheduler(clock)
    private val uploads = FakeUploadPort()
    private val videos = testVideoQueuing(queue, events)
    private val archiveService = ArchiveService(queue, archive, events, clock, videos)
    private val routine = UploadRoutine(queue, uploads, fs, scheduler, clock, FixedRandom(17), events, archiveService, testPostUploadActions(fs, events))
    private val control = RunControlService(routine)

    @Test
    fun startingTheQueueRunsTheFirstJob() {
        queued("/videos/a.mp4")

        val status = control.startQueue(caller, StartQueue()).orFail()

        assertEquals(RunStatus(RunState.QUEUE_ONLY), status)
        assertEquals(listOf("/videos/a.mp4"), uploads.requests.map { it.videoFile })
    }

    /** analysis/05 1.1: stop cancels the upload; the job resumes when the run starts again (spec/05). */
    @Test
    fun stoppingInterruptsTheRunningJob() {
        val entry = queued("/videos/a.mp4")
        control.startQueue(caller, StartQueue()).orFail()

        val status = control.stop(caller).orFail()

        assertEquals(RunStatus(RunState.STOPPED), status)
        assertEquals(JobState.INTERRUPTED, queue.find(entry.id)?.state)
    }

    private fun queued(path: String): QueueEntry {
        fs.directory(path.substringBeforeLast('/'))
        fs.file(path)
        return queue.add(QueueEntry(TestAccounts.A.id, TemplateId(1), path))
    }
}
