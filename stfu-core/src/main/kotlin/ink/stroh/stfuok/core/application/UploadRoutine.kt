package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.BandwidthLimit
import ink.stroh.stfuok.core.domain.DetailField
import ink.stroh.stfuok.core.domain.JobError
import ink.stroh.stfuok.core.domain.JobNotice
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.NotificationEvent
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.domain.QueueFilter
import ink.stroh.stfuok.core.domain.ResumeData
import ink.stroh.stfuok.core.domain.UploadRetry
import ink.stroh.stfuok.core.domain.UploadStep
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.inbound.BandwidthLimitPort
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.FileSystemPort
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import ink.stroh.stfuok.core.port.outbound.RunningStep
import ink.stroh.stfuok.core.port.outbound.ScheduledTask
import ink.stroh.stfuok.core.port.outbound.SchedulerPort
import ink.stroh.stfuok.core.port.outbound.StepListener
import ink.stroh.stfuok.core.port.outbound.PlaylistTaskPort
import ink.stroh.stfuok.core.port.outbound.StepOutcome
import ink.stroh.stfuok.core.port.outbound.StepRequest
import ink.stroh.stfuok.core.port.outbound.UploadPort
import ink.stroh.stfuok.core.port.outbound.UploadProgress
import java.time.Clock
import java.time.Duration
import java.time.Instant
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
    private val postUpload: PostUploadActions,
    private val notifications: NotificationService,
    private val retry: UploadRetry = UploadRetry(),
    /** PS8: the playlist service; without one the service route fails with PLAYLIST_SERVICE_NOT_SET_UP. */
    playlistTasks: PlaylistTaskPort? = null,
) : BandwidthLimitPort {
    private val playlistService = playlistTasks?.let(::PlaylistServiceStep)

    /** Whether the routine runs (C13 adds full run control). */
    private var started = false

    /** The job that holds the one upload slot (analysis/04 1.4), if any. */
    private var current: QueueEntryId? = null

    init {
        // Entries added or changed elsewhere (queue, scan, archive) may be new candidates.
        events.subscribe(CallerContext.LOCAL_DESKTOP) { queueChanged() }
    }

    /** The step that runs now. */
    private var runningStep: RunningStep? = null

    /** A job paused, cancelled or removed elsewhere gives up the slot (DEC Q33h); then the next one may start. */
    private fun queueChanged() {
        val holder = current
        if (holder != null && givenUp(holder)) {
            runningStep?.cancel()
            runningStep = null
            current = null
        }
        waits.keys.filter { givenUp(it) }.forEach { waits.remove(it)?.cancel() }
        next()
    }

    private fun givenUp(id: QueueEntryId) = queue.find(id)?.state.let { it == null || it in GIVEN_UP }

    /** The pending retry or quota wait of each job (analysis/04 1.5). */
    private val waits = mutableMapOf<QueueEntryId, ScheduledTask>()

    /** In memory only, reset at every start like in the old app (DEC Q36). */
    private var limit = BandwidthLimit()

    override fun bandwidthLimit(caller: CallerContext): UseCaseResult<BandwidthLimit> = UseCaseResult.Success(limit)

    /** A limit below 1 byte per second is set as 1 (DEC Q41). */
    override fun setBandwidthLimit(caller: CallerContext, limit: BandwidthLimit): UseCaseResult<BandwidthLimit> {
        this.limit = limit.copy(bytesPerSecond = limit.bytesPerSecond.coerceAtLeast(1))
        throttledStep?.takeIf { it === runningStep }?.changeBandwidthLimit(activeLimit())
        return UseCaseResult.Success(this.limit)
    }

    /** The running step if it uploads a file, so a new limit reaches it at once (DEC Q38). */
    private var throttledStep: RunningStep? = null

    private fun activeLimit(): Long? = limit.bytesPerSecond.takeIf { limit.enabled }

    /** The limit for [step]: the old app throttled the video and thumbnail streams only (analysis/04 1.6). */
    private fun limitFor(step: UploadStep): Long? = activeLimit()?.takeIf { step in THROTTLED }

    /** Runs once the slot is free after [finishThenStop], when the routine has stopped (DEC Q47e). */
    private var whenFinished: (() -> Unit)? = null

    /** Lets the job in the slot finish, then stops and runs [then]; at once when the slot is free (DEC Q47e). */
    fun finishThenStop(then: () -> Unit) {
        whenFinished = then
        next()
    }

    /** Whether the jobs a crash or quit left busy were already made resumable (DEC Q34e). */
    private var recovered = false

    fun start() {
        if (!recovered) recoverBusyJobs()
        started = true
        next()
    }

    /** Jobs saved while busy no longer block the slot after a restart; they resume with their handle (R5, spec/05). */
    private fun recoverBusyJobs() {
        recovered = true
        val busy = setOf(JobState.RUNNING, JobState.BROKE, JobState.QUOTA_REACHED)
        queue.query(QueueFilter(states = busy), PageRequest(0, Int.MAX_VALUE)).items.forEach { entry ->
            queue.update(entry.afterRestart())?.let { events.publishQueueEntry(EventType.QUEUE_ENTRY_CHANGED, it) }
        }
    }

    /**
     * Stops the routine (minimal; C13 adds finish-then-stop and end actions). The running job and the waiting ones
     * become INTERRUPTED, so they resume when the routine runs again (spec/05); a quota wait still holds back its
     * account until its time.
     */
    fun stop() {
        started = false
        whenFinished = null
        runningStep?.cancel()
        runningStep = null
        waits.values.forEach { it.cancel() }
        val busy = listOfNotNull(current) + waits.keys
        waits.clear()
        current = null
        busy.mapNotNull { queue.find(it) }.forEach { changeState(it, JobState.INTERRUPTED) }
    }

    /** Starts the first candidate if the routine runs and the slot is free. */
    private fun next() {
        if (current == null) whenFinished?.let { then ->
            stop()
            then()
            return
        }
        if (!started || current != null) return
        val entry = candidates().firstOrNull() ?: return
        if (fs.stat(entry.videoFile) == null) return fail(entry, JobError.VIDEO_FILE_MISSING)
        current = entry.id
        val running = changeState(entry.copy(uploadStarted = true), JobState.RUNNING)
        if (!entry.uploadStarted) notifications.notify(NotificationEvent.UPLOAD_STARTED, running)
        val step = stepAfter(running, null)
        if (step == null) complete(running) else run(running, step)
    }

    /**
     * Waiting entries in queue order, without the accounts that wait for quota (DEC Q33f, Q33h); the first one fails
     * when its file is missing (DEC Q48).
     */
    private fun candidates(): List<QueueEntry> {
        val now = clock.instant()
        return queue.query(QueueFilter(states = setOf(JobState.NOT_STARTED, JobState.INTERRUPTED)), PageRequest(0, Int.MAX_VALUE))
            .items.filter { it.readyForUpload && quotaUntil[it.accountId]?.isAfter(now) != true }
    }

    private fun run(job: QueueEntry, step: UploadStep) {
        events.publish(EventType.UPLOAD_STEP_STARTED, "queueEntry:${job.id.value}", job.accountId, mapOf("step" to step.name))
        if (step == UploadStep.PLAYLIST_SERVICE) return runPlaylistService(job)
        val entry = if (step == UploadStep.VIDEO) withResumableSession(job) else job
        if (attempts[entry.id]?.step != step) attempts[entry.id] = Attempts(step)
        val listener = Listener(entry.id, step, entry.details, if (step == UploadStep.VIDEO) fingerprint(entry) else null)
        val handle = if (step == UploadStep.VIDEO) entry.resumeData?.resumeHandle else null
        val request = StepRequest(entry.accountId, step, entry.videoFile, entry.videoId, entry.details, handle, limitFor(step), entry.changedDetails)
        runningStep = uploads.start(request, listener)
        throttledStep = runningStep.takeIf { step in THROTTLED }
    }

    /**
     * PS8 P4, P5: the playlist service step runs here, not through the upload port; it answers at once. A success keeps
     * the task id; a temporary failure is a failed attempt like any other step's.
     */
    private fun runPlaylistService(entry: QueueEntry) {
        if (attempts[entry.id]?.step != UploadStep.PLAYLIST_SERVICE) attempts[entry.id] = Attempts(UploadStep.PLAYLIST_SERVICE)
        val outcome = playlistService?.run(entry) ?: PlaylistServiceStep.Outcome.Failed(JobError.PLAYLIST_SERVICE_NOT_SET_UP)
        when (outcome) {
            is PlaylistServiceStep.Outcome.Succeeded -> {
                val kept = queue.update(entry.copy(playlistServiceTaskId = outcome.taskId))!!
                continueAfter(succeeded(kept, UploadStep.PLAYLIST_SERVICE, kept.details, null), UploadStep.PLAYLIST_SERVICE)
            }
            is PlaylistServiceStep.Outcome.Retry -> failedAttempt(entry, UploadStep.PLAYLIST_SERVICE)
            is PlaylistServiceStep.Outcome.Failed -> fail(entry, outcome.error)
        }
    }

    /** Drops the handle of a file that changed since its session started: the upload starts over (spec/05). */
    private fun withResumableSession(entry: QueueEntry): QueueEntry {
        val data = entry.resumeData ?: return entry
        val file = fs.stat(entry.videoFile)
        if (file != null && file.size == data.fileSize && file.lastModified == data.fileModified) return entry
        val restarted = queue.update(entry.copy(resumeData = null, notice = JobNotice.RESTARTED_FILE_CHANGED))!!
        events.publishQueueEntry(EventType.QUEUE_ENTRY_CHANGED, restarted)
        return restarted
    }

    /** The server dropped the session: forget its handle and upload again at once, not as an attempt (DEC Q34g). */
    private fun startOver(entry: QueueEntry, step: UploadStep) {
        val restarted = queue.update(entry.copy(resumeData = null, notice = JobNotice.RESTARTED_SESSION_EXPIRED))!!
        events.publishQueueEntry(EventType.QUEUE_ENTRY_CHANGED, restarted)
        run(restarted, step)
    }

    /** The file as the upload session started with it: from the resume data, else from the file now (DEC Q34b). */
    private fun fingerprint(entry: QueueEntry): Fingerprint? =
        entry.resumeData?.let { Fingerprint(it.fileSize, it.fileModified) }
            ?: fs.stat(entry.videoFile)?.let { Fingerprint(it.size, it.lastModified) }

    private data class Fingerprint(val size: Long, val modified: Instant)

    /** Announces the progress of the video step without the handle (spec/05, DEC Q34d). */
    private fun announce(entryId: QueueEntryId, progress: UploadProgress, fingerprint: Fingerprint) {
        val entry = queue.find(entryId) ?: return
        val data = mapOf(
            "videoFile" to entry.videoFile,
            "confirmedBytes" to maxOf(progress.sentBytes, progress.confirmedBytes).toString(),
            "fileSize" to fingerprint.size.toString(),
        )
        events.publish(EventType.UPLOAD_PROGRESS, "queueEntry:${entry.id.value}", entry.accountId, data)
    }

    /** Persists the handle after each confirmed chunk, so it survives a crash (spec/05, DEC Q34c), without a new version (Q252). */
    private fun storeResumeData(entryId: QueueEntryId, progress: UploadProgress, fingerprint: Fingerprint) {
        val handle = progress.resumeHandle ?: return
        val data = ResumeData(handle, progress.confirmedBytes, fingerprint.size, fingerprint.modified, clock.instant())
        queue.saveResumeData(entryId, data)
    }

    /**
     * A step that ran with details edited meanwhile stays open, so it runs again with the new ones (DEC Q33b). After
     * the insert every detail field counts as changed (SC16 (a)); the details step sent the changed ones, so
     * only those edited since it started stay (SC17).
     */
    private fun succeeded(entry: QueueEntry, step: UploadStep, sent: VideoDetails, videoId: String?): QueueEntry {
        val done = if (step in sent.stepsAffectedBy(entry.details)) entry.doneSteps else entry.doneSteps + step
        val resumeData = if (step == UploadStep.VIDEO) null else entry.resumeData
        val changed = when (step) {
            UploadStep.VIDEO -> DetailField.entries.toSet()
            UploadStep.DETAILS -> sent.changedFields(entry.details)
            else -> entry.changedDetails
        }
        return queue.update(entry.copy(doneSteps = done, videoId = videoId ?: entry.videoId, resumeData = resumeData, changedDetails = changed))!!
    }

    /** Runs the next step the job needs after [done], or completes the job. */
    private fun continueAfter(entry: QueueEntry, done: UploadStep) {
        val next = stepAfter(entry, done)
        if (next == null) complete(entry) else run(entry, next)
    }

    /** The first needed step that is not done yet, looking after [done] first and then from the start. */
    private fun stepAfter(entry: QueueEntry, done: UploadStep?): UploadStep? {
        val open = UploadStep.entries.filter { it !in entry.doneSteps && needed(entry, it) }
        return open.firstOrNull { done == null || it > done } ?: open.firstOrNull()
    }

    /** A step without anything to do counts as done (analysis/04 1.2); the playlist goes one of two routes (DEC Q288). */
    private fun needed(entry: QueueEntry, step: UploadStep) = when (step) {
        UploadStep.THUMBNAIL -> entry.details.thumbnail?.let { fs.stat(it) } != null
        UploadStep.PLAYLIST -> !entry.details.playlistId.isNullOrBlank() && !entry.details.playlistViaService
        UploadStep.PLAYLIST_SERVICE ->
            (!entry.details.playlistId.isNullOrBlank() && entry.details.playlistViaService) || entry.playlistServiceTaskId != null
        else -> true
    }

    /** The attempts of the step that runs now (analysis/04 1.5). */
    private class Attempts(val step: UploadStep) {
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
    }

    /** The attempts of each started job's current step; kept while a job waits for quota. */
    private val attempts = mutableMapOf<QueueEntryId, Attempts>()

    /** Accounts that wait for the quota reset, and until when (DEC Q33f). */
    private val quotaUntil = mutableMapOf<AccountId, Instant>()

    /** After the last attempt the job needs attention at once; the old app waited once more first. */
    private fun failedAttempt(entry: QueueEntry, step: UploadStep, quota: Boolean = false) {
        val counted = attempts.getValue(entry.id)
        counted.failure()
        when {
            counted.failed >= retry.maxAttempts -> fail(entry, JobError.UPLOAD_FAILED)
            quota -> waitForQuota(entry)
            else -> retryLater(entry, step)
        }
    }

    /**
     * The daily quota resets at midnight Pacific Time (analysis/04 3.2); the step runs again then plus 1 to 59
     * random minutes. The old app used 09:00 local time. Meanwhile the slot is free for other accounts, and the job
     * goes on at the same step when it is resumed (DEC Q33f, Q33h).
     */
    private fun waitForQuota(entry: QueueEntry) {
        val now = clock.instant()
        val retryAt = now.atZone(QUOTA_ZONE).toLocalDate().plusDays(1).atStartOfDay(QUOTA_ZONE)
            .plusMinutes(random.nextInt(1, 60).toLong()).toInstant()
        changeState(entry, JobState.QUOTA_REACHED, retryAt)
        quotaUntil[entry.accountId] = retryAt
        current = null
        waits[entry.id] = scheduler.schedule(Duration.between(now, retryAt)) {
            waits -= entry.id
            quotaUntil.remove(entry.accountId, retryAt)
            queue.find(entry.id)?.let { changeState(it, JobState.INTERRUPTED) }
            next()
        }
        next()
    }

    private fun fail(entry: QueueEntry, error: JobError) {
        val failed = queue.update(entry.copy(state = JobState.ERROR, error = error))!!
        current = null
        attempts -= entry.id
        notifications.notify(NotificationEvent.UPLOAD_FAILED, failed)
        events.publishQueueEntry(EventType.QUEUE_ENTRY_CHANGED, failed)
        next()
    }

    /** analysis/04 1.5: the job is broken until the same step runs again after the wait. */
    private fun retryLater(entry: QueueEntry, step: UploadStep) {
        changeState(entry, JobState.BROKE, clock.instant().plus(retry.wait))
        waits[entry.id] = scheduler.schedule(retry.wait) {
            waits -= entry.id
            val waited = queue.find(entry.id) ?: return@schedule
            run(changeState(waited, JobState.RUNNING), step)
        }
    }

    /**
     * A successful job runs its post-upload actions, then goes to the archive with its final path; "finished" is
     * notified before the completed event, which may end the run (DEC Q22h, Q33b, Q45); then the next job starts.
     */
    private fun complete(entry: QueueEntry) {
        val successful = changeState(entry, JobState.SUCCESSFUL)
        current = null
        attempts -= entry.id
        val finished = postUpload.afterSuccess(successful)
        val final = if (finished.videoFile != successful.videoFile) queue.update(finished)!! else successful
        archive.archiveSuccessful(entry.id)
        notifications.notify(NotificationEvent.UPLOAD_FINISHED, final)
        events.publishQueueEntry(EventType.QUEUE_ENTRY_COMPLETED, final)
        next()
    }

    private fun changeState(entry: QueueEntry, state: JobState, retryAt: Instant? = null): QueueEntry {
        val changed = queue.update(entry.copy(state = state, retryAt = retryAt))!!
        events.publishQueueEntry(EventType.QUEUE_ENTRY_CHANGED, changed)
        return changed
    }

    private inner class Listener(
        private val entryId: QueueEntryId,
        private val step: UploadStep,
        private val sent: VideoDetails,
        private val fingerprint: Fingerprint?,
    ) : StepListener {
        override fun progress(progress: UploadProgress) {
            attempts[entryId]?.takeIf { it.step == step }?.progress(progress.confirmedBytes)
            if (fingerprint != null) {
                storeResumeData(entryId, progress, fingerprint)
                // A session that just started has no bytes yet; the taskbar stays "indeterminate" (DEC C3, Q54).
                if (maxOf(progress.sentBytes, progress.confirmedBytes) > 0) announce(entryId, progress, fingerprint)
            }
        }

        override fun finished(outcome: StepOutcome) {
            val entry = queue.find(entryId) ?: return
            when (outcome) {
                is StepOutcome.Succeeded -> continueAfter(succeeded(entry, step, sent, outcome.videoId), step)
                is StepOutcome.Failed -> failedAttempt(entry, step)
                is StepOutcome.QuotaExceeded -> failedAttempt(entry, step, quota = true)
                is StepOutcome.AuthorizationFailed -> fail(entry, JobError.AUTHORIZATION_FAILED)
                is StepOutcome.Rejected -> fail(entry, if (step == UploadStep.THUMBNAIL) JobError.THUMBNAIL_REJECTED else JobError.UPLOAD_FAILED)
                is StepOutcome.SessionExpired -> startOver(entry, step)
            }
        }
    }

    private companion object {
        /** Where the YouTube Data API quota resets at midnight (ADD 5). */
        val QUOTA_ZONE: ZoneId = ZoneId.of("America/Los_Angeles")

        /** The steps that upload a file and so obey the bandwidth limit (analysis/04 1.6). */
        val THROTTLED = setOf(UploadStep.VIDEO, UploadStep.THUMBNAIL)

        /** States in which a job no longer holds the slot because the user acted. */
        val GIVEN_UP = setOf(JobState.PAUSED, JobState.CANCELED)
    }
}
