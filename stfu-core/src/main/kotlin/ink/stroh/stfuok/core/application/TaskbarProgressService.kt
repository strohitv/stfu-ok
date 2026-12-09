package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.domain.QueueFilter
import ink.stroh.stfuok.core.domain.RunState
import ink.stroh.stfuok.core.domain.UploadStep
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.EventPort
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.outbound.FileSystemPort
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import ink.stroh.stfuok.core.port.outbound.ScheduledTask
import ink.stroh.stfuok.core.port.outbound.SchedulerPort
import ink.stroh.stfuok.core.port.outbound.TaskbarProgressPort
import ink.stroh.stfuok.core.port.outbound.TaskbarState
import java.time.Clock
import java.time.Duration
import java.time.Instant

/**
 * Decides what the taskbar shows (spec/08, DEC Q53-Q55): the byte progress of the current batch of uploads of the
 * local machine, its state, throttled value updates, and clearing when nothing is left.
 */
class TaskbarProgressService(
    private val queue: QueueRepository,
    private val fs: FileSystemPort,
    events: EventPort,
    private val scheduler: SchedulerPort,
    private val clock: Clock,
    private val taskbar: TaskbarProgressPort,
    private val log: System.Logger = System.getLogger(TaskbarProgressService::class.java.name),
) {
    /** Confirmed bytes of the video step per job, from its progress events. */
    private val confirmed = mutableMapOf<QueueEntryId, Long>()

    /** Sizes of the jobs finished in this batch; they count until the indicator is cleared (DEC Q53). */
    private val finished = mutableMapOf<QueueEntryId, Long>()

    /** Whether the run is stopped, from the run state events; it starts stopped (DEC Q47, Q54). */
    private var stopped = true

    /** What the taskbar shows now; null when cleared. */
    private var shownState: TaskbarState? = null
    private var shownValue: Double? = null

    /** Throttling of value updates (DEC Q55): when the last one went out, and the latest one held back. */
    private var lastValueAt: Instant? = null
    private var heldBack: Double? = null
    private var trailing: ScheduledTask? = null

    init {
        events.subscribe(CallerContext.LOCAL_DESKTOP) { onEvent(it) }
    }

    private fun onEvent(event: Event) {
        if (event.type == EventType.UPLOAD_PROGRESS) confirmed[entryId(event)] = event.data.getValue("confirmedBytes").toLong()
        if (event.type == EventType.RUN_STATE_CHANGED) stopped = event.data["state"] == RunState.STOPPED.name
        refresh()
    }

    private fun refresh() {
        val entries = queue.query(QueueFilter(states = OPEN + JobState.SUCCESSFUL + JobState.ERROR), PageRequest(0, Int.MAX_VALUE)).items
        entries.filter { it.state == JobState.SUCCESSFUL }.forEach { finished.getOrPut(it.id) { size(it) } }
        val open = entries.filter { it.state in OPEN && !it.skipped }
        if (open.isEmpty() && entries.none { it.state == JobState.ERROR }) {
            if (shownState != null) safely { taskbar.clear() }
            shownState = null
            shownValue = null
            heldBack = null
            trailing?.cancel()
            trailing = null
            finished.clear()
            confirmed.clear()
            return
        }
        val total = finished.values.sum() + open.sumOf(::size)
        val done = finished.values.sum() + open.sumOf(::doneBytes)
        val state = when {
            entries.any { it.state == JobState.ERROR } -> TaskbarState.ERROR
            stopped && open.isNotEmpty() -> TaskbarState.PAUSED
            open.none { it.state == JobState.RUNNING } && open.any { it.state in WAITING } -> TaskbarState.PAUSED
            open.any(::waitsForFirstProgress) -> TaskbarState.INDETERMINATE
            else -> TaskbarState.NORMAL
        }
        if (state != shownState) safely { taskbar.setState(state) }
        shownState = state
        if (state == TaskbarState.INDETERMINATE) return
        offer(if (total == 0L) 0.0 else done.toDouble() / total)
    }

    /** Sends [value] at once, or holds it back until the interval since the last value is over (DEC Q55). */
    private fun offer(value: Double) {
        if (value == shownValue) {
            heldBack = null
            return
        }
        val now = clock.instant()
        val due = lastValueAt?.plus(THROTTLE)
        if (due == null || !now.isBefore(due)) return send(value)
        heldBack = value
        if (trailing == null) {
            trailing = scheduler.schedule(Duration.between(now, due)) {
                trailing = null
                heldBack?.let(::send)
            }
        }
    }

    private fun send(value: Double) {
        heldBack = null
        safely { taskbar.setProgress(value) }
        shownValue = value
        lastValueAt = clock.instant()
    }

    /** Adapters must not throw (spec/08); if one does anyway, it never reaches the core. */
    private fun safely(call: () -> Unit) {
        try {
            call()
        } catch (e: RuntimeException) {
            log.log(System.Logger.Level.WARNING, "Taskbar progress failed: {0}", e.message ?: e.javaClass.simpleName)
        }
    }

    private fun waitsForFirstProgress(entry: QueueEntry) =
        entry.state == JobState.RUNNING && UploadStep.VIDEO !in entry.doneSteps && entry.id !in confirmed

    private fun doneBytes(entry: QueueEntry): Long =
        if (UploadStep.VIDEO in entry.doneSteps) size(entry) else confirmed[entry.id] ?: 0L

    private fun size(entry: QueueEntry): Long = entry.resumeData?.fileSize ?: fs.stat(entry.videoFile)?.size ?: 0L

    private fun entryId(event: Event) = QueueEntryId(event.entityId.substringAfter(':').toLong())

    private companion object {
        val THROTTLE: Duration = Duration.ofMillis(250)

        val OPEN = setOf(
            JobState.NOT_STARTED, JobState.RUNNING, JobState.PAUSED, JobState.BROKE, JobState.QUOTA_REACHED, JobState.INTERRUPTED,
        )

        /** Paused by the user, waiting for the quota, or waiting to retry (DEC Q54). */
        val WAITING = setOf(JobState.PAUSED, JobState.BROKE, JobState.QUOTA_REACHED)
    }
}
