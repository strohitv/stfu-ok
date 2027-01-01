package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.ArchiveService
import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.TaskbarProgressService
import ink.stroh.stfuok.core.application.UploadRoutine
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.RunState
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.outbound.StepOutcome
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals

/** spec/08, DEC Q53-Q55: the taskbar follows the real events of the upload routine. */
class TaskbarProgressWithRoutineTest {

    private val fs = InMemoryFileSystem()
    private val queue = InMemoryQueueRepository()
    private val archive = InMemoryArchiveRepository()
    private val clock = MutableClock()
    private val events = EventBus(clock)
    private val scheduler = ManualScheduler(clock)
    private val uploads = FakeUploadPort()
    private val taskbar = FakeTaskbarProgress()
    private val routine = UploadRoutine(
        queue, uploads, fs, scheduler, clock, FixedRandom(17), events,
        ArchiveService(queue, archive, events, clock, FakeTransactions(), testVideoQueuing(queue, events)), testPostUploadActions(fs, events),
        testNotifications(),
    )

    init {
        TaskbarProgressService(queue, fs, events, scheduler, clock, taskbar, RecordingLogger())
    }

    /** Each job is indeterminate until its first progress; the bar fills once over both and is cleared at the end. */
    @Test
    fun twoUploadsFillTheBarOnceAndClearIt() {
        queued("/videos/a.mp4", 400)
        queued("/videos/b.mp4", 600)
        events.publish(EventType.RUN_STATE_CHANGED, "run", null, mapOf("state" to RunState.QUEUE_ONLY.name))
        routine.start()

        listOf(200L, 400L).forEach { step(it) }
        uploads.finish(StepOutcome.Succeeded("vid-a"))
        uploads.finish(StepOutcome.Succeeded())
        listOf(300L, 600L).forEach { step(it) }
        uploads.finish(StepOutcome.Succeeded("vid-b"))
        uploads.finish(StepOutcome.Succeeded())

        assertEquals(
            listOf(
                "state NORMAL", "progress 0.0", "state INDETERMINATE", "state NORMAL", "progress 0.2", "progress 0.4",
                "state INDETERMINATE", "state NORMAL", "progress 0.7", "progress 1.0", "clear",
            ),
            taskbar.calls,
        )
    }

    private fun step(confirmed: Long) {
        uploads.progress(confirmed)
        scheduler.advance(Duration.ofSeconds(1))
    }

    private fun queued(path: String, size: Long): QueueEntry {
        fs.file(path, size)
        return queue.add(QueueEntry(TestAccounts.A.id, null, path))
    }
}
