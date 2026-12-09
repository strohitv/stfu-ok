package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.JobError
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.domain.QueueFilter
import ink.stroh.stfuok.core.domain.UploadRetry
import ink.stroh.stfuok.core.domain.UploadStep
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.outbound.FileSystemPort
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import ink.stroh.stfuok.core.port.outbound.SchedulerPort
import ink.stroh.stfuok.core.port.outbound.StepListener
import ink.stroh.stfuok.core.port.outbound.StepOutcome
import ink.stroh.stfuok.core.port.outbound.StepRequest
import ink.stroh.stfuok.core.port.outbound.UploadPort
import java.time.Clock
import java.time.Duration
import java.time.ZoneId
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
    private val retry: UploadRetry = UploadRetry(),
) {
    /** Whether the routine runs (C13 adds full run control). */
    private var started = false

    /** The job that holds the one upload slot (analysis/04 1.4), if any. */
    private var current: QueueEntryId? = null

    init {
        // Entries added or changed elsewhere (queue, scan, archive) may be new candidates.
        events.subscribe(CallerContext.LOCAL_DESKTOP) { next() }
    }

    fun start() {
        started = true
        next()
    }

    /** Starts the first candidate if the routine runs and the slot is free. */
    private fun next() {
        if (!started || current != null) return
        val entry = candidates().firstOrNull() ?: return
        current = entry.id
        run(changeState(entry, JobState.RUNNING), UploadStep.VIDEO)
    }

    private fun candidates(): List<QueueEntry> =
        queue.query(QueueFilter(states = setOf(JobState.NOT_STARTED, JobState.INTERRUPTED)), PageRequest(0, Int.MAX_VALUE))
            .items.filter { it.readyForUpload && fs.stat(it.videoFile) != null }

    private fun run(entry: QueueEntry, step: UploadStep) {
        if (attempts?.isFor(entry.id, step) != true) attempts = Attempts(entry.id, step)
        uploads.start(StepRequest(entry.accountId, step, entry.videoFile, entry.videoId, entry.details), Listener(entry.id, step))
    }

    private fun withVideoId(entry: QueueEntry, videoId: String?): QueueEntry =
        if (videoId == null) entry else queue.update(entry.copy(videoId = videoId))!!

    /** Runs the next step the job needs after [done], or completes the job. */
    private fun continueAfter(entry: QueueEntry, done: UploadStep) {
        val next = UploadStep.entries.drop(done.ordinal + 1).firstOrNull { needed(entry, it) }
        if (next == null) complete(entry) else run(entry, next)
    }

    /** A step without anything to do counts as done (analysis/04 1.2); the playlist service is disabled in version 1 (ADD 5). */
    private fun needed(entry: QueueEntry, step: UploadStep) = when (step) {
        UploadStep.THUMBNAIL -> entry.details.thumbnail?.let { fs.stat(it) } != null
        UploadStep.PLAYLIST -> entry.details.playlistId != null
        UploadStep.PLAYLIST_SERVICE -> false
        else -> true
    }

    /** The attempts of the step that runs now (analysis/04 1.5). */
    private class Attempts(val entryId: QueueEntryId, val step: UploadStep) {
        var failed = 0
        private var confirmed = 0L
        private var progressed = false

        fun progress(confirmedBytes: Long) {
            if (confirmedBytes > confirmed) {
                confirmed = confirmedBytes
                progressed = true
            }
        }

        /** Counts a failed attempt; one that made progress starts the count anew (DEC Q33e). */
        fun failure() {
            if (progressed) failed = 0
            progressed = false
            failed++
        }

        fun isFor(entryId: QueueEntryId, step: UploadStep) = this.entryId == entryId && this.step == step
    }

    private var attempts: Attempts? = null

    /** After the last attempt the job needs attention at once; the old app waited once more first. */
    private fun failedAttempt(entry: QueueEntry, step: UploadStep, quota: Boolean = false) {
        val current = attempts!!
        current.failure()
        when {
            current.failed >= retry.maxAttempts -> fail(entry, JobError.UPLOAD_FAILED)
            quota -> waitForQuota(entry, step)
            else -> retryLater(entry, step)
        }
    }

    /**
     * The daily quota resets at midnight Pacific Time (analysis/04 3.2); the step runs again then plus 1 to 59
     * random minutes. The old app used 09:00 local time.
     */
    private fun waitForQuota(entry: QueueEntry, step: UploadStep) {
        changeState(entry, JobState.QUOTA_REACHED)
        val now = clock.instant()
        val retryAt = now.atZone(QUOTA_ZONE).toLocalDate().plusDays(1).atStartOfDay(QUOTA_ZONE)
            .plusMinutes(random.nextInt(1, 60).toLong()).toInstant()
        scheduler.schedule(Duration.between(now, retryAt)) {
            val waited = queue.find(entry.id) ?: return@schedule
            run(changeState(waited, JobState.RUNNING), step)
        }
    }

    private fun fail(entry: QueueEntry, error: JobError) {
        val failed = queue.update(entry.copy(state = JobState.ERROR, error = error))!!
        current = null
        events.publishQueueEntry(EventType.QUEUE_ENTRY_CHANGED, failed)
        next()
    }

    /** analysis/04 1.5: the job is broken until the same step runs again after the wait. */
    private fun retryLater(entry: QueueEntry, step: UploadStep) {
        changeState(entry, JobState.BROKE)
        scheduler.schedule(retry.wait) {
            val waited = queue.find(entry.id) ?: return@schedule
            run(changeState(waited, JobState.RUNNING), step)
        }
    }

    /** A successful job goes to the archive at once (DEC Q22h, Q33b); then the next job starts. */
    private fun complete(entry: QueueEntry) {
        changeState(entry, JobState.SUCCESSFUL)
        current = null
        archive.archiveSuccessful(entry.id)
        next()
    }

    private fun changeState(entry: QueueEntry, state: JobState): QueueEntry {
        val changed = queue.update(entry.copy(state = state))!!
        events.publishQueueEntry(EventType.QUEUE_ENTRY_CHANGED, changed)
        return changed
    }

    private inner class Listener(private val entryId: QueueEntryId, private val step: UploadStep) : StepListener {
        override fun progress(confirmedBytes: Long) {
            attempts?.takeIf { it.isFor(entryId, step) }?.progress(confirmedBytes)
        }

        override fun finished(outcome: StepOutcome) {
            val entry = queue.find(entryId) ?: return
            when (outcome) {
                is StepOutcome.Succeeded -> continueAfter(withVideoId(entry, outcome.videoId), step)
                is StepOutcome.Failed -> failedAttempt(entry, step)
                is StepOutcome.QuotaExceeded -> failedAttempt(entry, step, quota = true)
                is StepOutcome.AuthorizationFailed -> fail(entry, JobError.AUTHORIZATION_FAILED)
            }
        }
    }

    private companion object {
        /** Where the YouTube Data API quota resets at midnight (ADD 5). */
        val QUOTA_ZONE: ZoneId = ZoneId.of("America/Los_Angeles")
    }
}
