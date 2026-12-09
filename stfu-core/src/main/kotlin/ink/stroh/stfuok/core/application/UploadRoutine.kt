package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.QueueFilter
import ink.stroh.stfuok.core.domain.UploadStep
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.outbound.FileSystemPort
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import ink.stroh.stfuok.core.port.outbound.SchedulerPort
import ink.stroh.stfuok.core.port.outbound.StepListener
import ink.stroh.stfuok.core.port.outbound.StepOutcome
import ink.stroh.stfuok.core.port.outbound.StepRequest
import ink.stroh.stfuok.core.port.outbound.UploadPort
import java.time.Clock
import java.util.random.RandomGenerator

/**
 * The upload routine (ADD 5, analysis/04): runs one job at a time as a
 * pipeline of steps with per-step retry. Minimal start and stop; full run
 * control comes with C13.
 */
class UploadRoutine(
    private val queue: QueueRepository,
    private val uploads: UploadPort,
    private val fs: FileSystemPort,
    private val scheduler: SchedulerPort,
    private val clock: Clock,
    private val random: RandomGenerator,
    private val events: EventBus,
    private val archive: ArchiveService,
) {
    fun start() {
        val entry = candidates().firstOrNull() ?: return
        val running = queue.update(entry.copy(state = JobState.RUNNING))!!
        events.publishQueueEntry(EventType.QUEUE_ENTRY_CHANGED, running)
        uploads.start(StepRequest(running.accountId, UploadStep.VIDEO, running.videoFile, null, running.details), Listener())
    }

    private fun candidates(): List<QueueEntry> =
        queue.query(QueueFilter(states = setOf(JobState.NOT_STARTED, JobState.INTERRUPTED)), PageRequest(0, Int.MAX_VALUE))
            .items.filter { it.readyForUpload }

    private inner class Listener : StepListener {
        override fun progress(confirmedBytes: Long) {
        }

        override fun finished(outcome: StepOutcome) {
        }
    }
}
