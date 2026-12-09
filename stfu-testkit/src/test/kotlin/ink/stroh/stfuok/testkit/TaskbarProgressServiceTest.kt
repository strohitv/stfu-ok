package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.TaskbarProgressService
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.ResumeData
import ink.stroh.stfuok.core.domain.RunState
import ink.stroh.stfuok.core.domain.UploadStep
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.outbound.TaskbarState
import java.time.Duration
import java.time.Instant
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

        assertEquals(TaskbarState.NORMAL to 0.25, taskbar.state to settledProgress())
    }

    /** DEC Q53: a job finished in this batch keeps counting after it left the queue, so the bar never jumps back. */
    @Test
    fun aFinishedJobKeepsCountingAfterItLeftTheQueue() {
        running()
        val a = changed(queued("/videos/a.mp4", 400).copy(state = JobState.RUNNING))
        val b = queued("/videos/b.mp4", 600)
        progress(a, 400)
        changed(queue.find(a.id)!!.copy(state = JobState.SUCCESSFUL))
        removed(a)

        progress(changed(b.copy(state = JobState.RUNNING)), 300)

        assertEquals(0.7, settledProgress())
    }

    /** DEC Q53: only the video step has bytes; once it is done, the job counts as fully done. */
    @Test
    fun aJobWhoseVideoStepIsDoneCountsAsFullyDone() {
        running()
        queued("/videos/b.mp4", 600)

        changed(queued("/videos/a.mp4", 400).copy(state = JobState.RUNNING, doneSteps = setOf(UploadStep.VIDEO)))

        assertEquals(0.4, settledProgress())
    }

    /** DEC Q53: skipped and cancelled jobs are not open, so they do not count. */
    @Test
    fun skippedAndCancelledJobsDoNotCount() {
        running()
        changed(queued("/videos/skipped.mp4", 1000).copy(skipped = true))
        changed(queued("/videos/cancelled.mp4", 1000).copy(state = JobState.CANCELED))

        progress(changed(queued("/videos/a.mp4", 400).copy(state = JobState.RUNNING)), 200)

        assertEquals(0.5, settledProgress())
    }

    /** DEC Q53: the size comes from the resume data when there is one, else from the file. */
    @Test
    fun theSizeComesFromTheResumeDataFirst() {
        running()
        val resume = ResumeData("handle", 0, 1000, Instant.EPOCH, Instant.EPOCH)

        progress(changed(queued("/videos/a.mp4", 400).copy(state = JobState.RUNNING, resumeData = resume)), 250)

        assertEquals(0.25, settledProgress())
    }

    /** DEC Q54: a job that runs before its first byte progress shows "indeterminate", then "normal". */
    @Test
    fun aRunningJobIsIndeterminateUntilItsFirstProgress() {
        running()
        val entry = changed(queued("/videos/a.mp4", 400).copy(state = JobState.RUNNING))
        val before = taskbar.state

        progress(entry, 100)

        assertEquals(TaskbarState.INDETERMINATE to TaskbarState.NORMAL, before to taskbar.state)
    }

    /** DEC Q54: "paused" while the run is stopped and open jobs remain; the value stays. */
    @Test
    fun aStoppedRunWithOpenJobsShowsPaused() {
        running()
        val entry = changed(queued("/videos/a.mp4", 400).copy(state = JobState.RUNNING))
        progress(entry, 100)

        changed(queue.find(entry.id)!!.copy(state = JobState.INTERRUPTED))
        stopped()

        assertEquals(TaskbarState.PAUSED to 0.25, taskbar.state to settledProgress())
    }

    /** DEC Q54, Q47: the run starts stopped, so videos queued before it starts show "paused". */
    @Test
    fun videosQueuedBeforeTheRunStartsShowPaused() {
        queued("/videos/a.mp4", 400)

        assertEquals(TaskbarState.PAUSED, taskbar.state)
    }

    /** DEC Q54: "paused" while nothing runs and a job waits (pause, quota wait, retry wait of a broke job). */
    @Test
    fun aWaitingJobShowsPausedWhileNothingRuns() {
        running()
        val entry = queued("/videos/a.mp4", 400)
        queued("/videos/b.mp4", 400)
        val before = taskbar.state

        val shown = listOf(JobState.PAUSED, JobState.BROKE, JobState.QUOTA_REACHED).map {
            changed(queue.find(entry.id)!!.copy(state = it))
            taskbar.state
        }

        assertEquals(listOf(TaskbarState.NORMAL, TaskbarState.PAUSED, TaskbarState.PAUSED, TaskbarState.PAUSED), listOf(before) + shown)
    }

    /** DEC Q54: "error" comes first while any entry needs attention; the value stays the batch progress without it. */
    @Test
    fun anEntryInErrorShowsErrorBeforeAnythingElse() {
        running()
        val entry = changed(queued("/videos/a.mp4", 400).copy(state = JobState.RUNNING))
        progress(entry, 200)

        changed(queued("/videos/b.mp4", 400).copy(state = JobState.ERROR))

        assertEquals(TaskbarState.ERROR to 0.5, taskbar.state to settledProgress())
    }

    /** DEC Q54: cleared when no open job and no entry in error is left (the old app left a full bar). */
    @Test
    fun theTaskbarIsClearedWhenNothingIsLeft() {
        running()
        val entry = changed(queued("/videos/a.mp4", 400).copy(state = JobState.RUNNING))
        progress(entry, 400)
        changed(queue.find(entry.id)!!.copy(state = JobState.SUCCESSFUL))

        removed(entry)

        assertEquals("clear", taskbar.calls.last())
        assertEquals(null to null, taskbar.state to taskbar.progress)
    }

    /** DEC Q53: after clearing, a new batch starts without the jobs finished before. */
    @Test
    fun aNewBatchStartsAfterClearing() {
        running()
        val first = changed(queued("/videos/a.mp4", 400).copy(state = JobState.RUNNING))
        progress(first, 400)
        changed(queue.find(first.id)!!.copy(state = JobState.SUCCESSFUL))
        removed(first)

        progress(changed(queued("/videos/b.mp4", 400).copy(state = JobState.RUNNING)), 100)

        assertEquals(0.25, settledProgress())
    }

    /** DEC Q55: an unchanged state or value is not sent again, and nothing is cleared that is not shown. */
    @Test
    fun unchangedStatesAndValuesAreNotSentAgain() {
        running()
        val entry = queued("/videos/a.mp4", 400)
        scheduler.advance(Duration.ofSeconds(1))
        changed(entry.copy(state = JobState.RUNNING))
        progress(entry, 100)
        scheduler.advance(Duration.ofSeconds(1))
        progress(entry, 100)

        assertEquals(listOf("state NORMAL", "progress 0.0", "state INDETERMINATE", "state NORMAL", "progress 0.25"), taskbar.calls)
    }

    /** DEC Q55: at most one value per 250 ms; the latest held-back value follows at the end of the interval. */
    @Test
    fun valuesAreThrottledAndTheLatestOneFollows() {
        running()
        val entry = changed(queued("/videos/a.mp4", 400).copy(state = JobState.RUNNING))
        scheduler.advance(Duration.ofSeconds(1))
        progress(entry, 100)
        scheduler.advance(Duration.ofMillis(100))
        progress(entry, 200)
        scheduler.advance(Duration.ofMillis(100))
        progress(entry, 300)
        val withinTheInterval = values()

        scheduler.advance(Duration.ofMillis(50))

        assertEquals(listOf("progress 0.0", "progress 0.25"), withinTheInterval)
        assertEquals(listOf("progress 0.0", "progress 0.25", "progress 0.75"), values())
    }

    /** DEC Q55: state changes and clearing are not throttled, and a held-back value never follows a clear. */
    @Test
    fun statesAndClearingGoOutAtOnce() {
        running()
        val entry = changed(queued("/videos/a.mp4", 400).copy(state = JobState.RUNNING))
        scheduler.advance(Duration.ofSeconds(1))
        progress(entry, 100)
        progress(entry, 200)
        changed(queue.find(entry.id)!!.copy(state = JobState.QUOTA_REACHED))
        val paused = taskbar.state
        changed(queue.find(entry.id)!!.copy(state = JobState.CANCELED))

        scheduler.advance(Duration.ofSeconds(1))

        assertEquals(TaskbarState.PAUSED, paused)
        assertEquals("clear", taskbar.calls.last())
    }

    /** spec/08: a failing taskbar never throws into the core; the failure is logged. */
    @Test
    fun aFailingTaskbarIsLoggedAndNeverReachesTheCore() {
        taskbar.throwing = IllegalStateException("no taskbar")
        val seen = mutableListOf<EventType>()
        events.subscribe(CallerContext.LOCAL_DESKTOP) { seen += it.type }

        running()
        queued("/videos/a.mp4", 400)

        assertEquals(listOf(EventType.RUN_STATE_CHANGED, EventType.QUEUE_ENTRY_ADDED), seen)
        assertEquals(listOf("WARNING Taskbar progress failed: no taskbar"), log.entries.distinct())
    }

    /** The value once the throttle interval is over (DEC Q55). */
    private fun settledProgress(): Double? {
        scheduler.advance(Duration.ofMillis(250))
        return taskbar.progress
    }

    private fun running() = events.publish(EventType.RUN_STATE_CHANGED, "run", null, mapOf("state" to RunState.QUEUE_ONLY.name))

    private fun stopped() = events.publish(EventType.RUN_STATE_CHANGED, "run", null, mapOf("state" to RunState.STOPPED.name))

    private fun values() = taskbar.calls.filter { it.startsWith("progress") }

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

    private fun removed(entry: QueueEntry) {
        queue.remove(entry.id)
        publish(EventType.QUEUE_ENTRY_REMOVED, entry)
    }

    private fun progress(entry: QueueEntry, confirmed: Long) = events.publish(
        EventType.UPLOAD_PROGRESS, "queueEntry:${entry.id.value}", entry.accountId,
        mapOf("videoFile" to entry.videoFile, "confirmedBytes" to confirmed.toString(), "fileSize" to "0"),
    )

    private fun publish(type: EventType, entry: QueueEntry) =
        events.publish(type, "queueEntry:${entry.id.value}", entry.accountId, mapOf("state" to entry.state.name))
}
