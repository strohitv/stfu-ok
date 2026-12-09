package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.TaskbarProgressService
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.RunState
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.outbound.TaskbarState
import kotlin.test.Test
import kotlin.test.assertEquals

/** spec/08, DEC Q53-Q55: what the taskbar shows. */
class TaskbarProgressServiceTest {

    private val fs = InMemoryFileSystem()
    private val queue = InMemoryQueueRepository()
    private val clock = MutableClock()
    private val events = EventBus(clock)
    private val scheduler = ManualScheduler(clock)
    private val taskbar = FakeTaskbarProgress()
    private val log = RecordingLogger()

    init {
        TaskbarProgressService(queue, fs, events, scheduler, clock, taskbar, log)
    }

    /** DEC Q53: confirmed bytes of the running job over the sizes of the open jobs. */
    @Test
    fun aRunningJobShowsItsConfirmedBytesOverTheSizesOfTheOpenJobs() {
        running()
        val entry = changed(queued("/videos/a.mp4", 400).copy(state = JobState.RUNNING))
        queued("/videos/b.mp4", 600)

        progress(entry, 250)

        assertEquals(TaskbarState.NORMAL to 0.25, taskbar.state to taskbar.progress)
    }

    private fun running() = events.publish(EventType.RUN_STATE_CHANGED, "run", null, mapOf("state" to RunState.QUEUE_ONLY.name))

    private fun queued(path: String, size: Long): QueueEntry {
        fs.file(path, size)
        val added = queue.add(QueueEntry(TestAccounts.A.id, null, path))
        publish(EventType.QUEUE_ENTRY_ADDED, added)
        return added
    }

    private fun changed(entry: QueueEntry): QueueEntry {
        val updated = queue.update(entry)!!
        publish(EventType.QUEUE_ENTRY_CHANGED, updated)
        return updated
    }

    private fun progress(entry: QueueEntry, confirmed: Long) = events.publish(
        EventType.UPLOAD_PROGRESS, "queueEntry:${entry.id.value}", entry.accountId,
        mapOf("videoFile" to entry.videoFile, "confirmedBytes" to confirmed.toString(), "fileSize" to "0"),
    )

    private fun publish(type: EventType, entry: QueueEntry) =
        events.publish(type, "queueEntry:${entry.id.value}", entry.accountId, mapOf("state" to entry.state.name))
}
