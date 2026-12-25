package ink.stroh.stfuok.core.domain

import java.time.Instant

/**
 * A video in the upload queue with its state and the skip flag of the old
 * app ("ShouldBeSkipped"). Without a template the empty default template
 * applies (DEC Q24c, QL13). Id, version and position are assigned by the
 * repository; the version counts the stored changes (optimistic concurrency,
 * spec/09 rule 4), the position gives the queue order (DEC N1).
 */
data class QueueEntry(
    val accountId: AccountId,
    val templateId: TemplateId?,
    val videoFile: String,
    val state: JobState = JobState.NOT_STARTED,
    val skipped: Boolean = false,
    val resumeData: ResumeData? = null,
    val id: QueueEntryId = QueueEntryId(0),
    val version: Long = 0,
    val position: Long = 0,
    val details: VideoDetails = VideoDetails(),
    /** Set once the video step succeeded; the later steps need it. */
    val videoId: String? = null,
    /** Why the job is ERROR (DEC Q22a), else null. */
    val error: JobError? = null,
    /** The pipeline steps this job finished (DEC Q33h); a resumed job goes on with the others. */
    val doneSteps: Set<UploadStep> = emptySet(),
    val notice: JobNotice? = null,
    /** Where the video goes after a successful upload, decided when it is queued (DEC Q43); null: it stays. */
    val moveTarget: String? = null,
    /** False for an entry moved back from the archive with its template: no cleanup script runs (DEC Q44). */
    val runsCleanup: Boolean = true,
    /** Copied from the template when queued (DEC Q49). */
    val notifications: NotificationSettings = NotificationSettings(),
    /** Whether the routine has started this job before; "started" is notified only the first time (SC15). */
    val uploadStarted: Boolean = false,
    /** The detail fields changed since the last successful details step: all after the insert (SC16 (a), SC17). */
    val changedDetails: Set<DetailField> = emptySet(),
    /** When a BROKE or QUOTA_REACHED job tries again (DEC Q143); null in every other state. */
    val retryAt: Instant? = null,
    /** PS8 P3: the playlist service's task that adds the video to its playlist, once created. */
    val playlistServiceTaskId: Long? = null,
) {
    /** Whether the upload routine may take this entry: waiting to start or to resume, and not skipped. */
    val readyForUpload: Boolean get() = !skipped && (state == JobState.NOT_STARTED || state == JobState.INTERRUPTED)

    /** A job that was busy when the app stopped can resume (spec/05); in the old app it blocked the queue (analysis/04 R5). */
    fun afterRestart(): QueueEntry =
        if (state in BUSY) copy(state = JobState.INTERRUPTED) else this

    /** The entry after [command], or null if the command is not allowed in the current state. */
    fun execute(command: QueueCommand): QueueEntry? = when (command) {
        QueueCommand.PAUSE -> if (state in BUSY) copy(state = JobState.PAUSED) else null
        QueueCommand.CONTINUE -> if (state == JobState.PAUSED) copy(state = JobState.INTERRUPTED) else null
        QueueCommand.CANCEL -> if (state in CANCELABLE) startedOver().copy(state = JobState.CANCELED) else null
        QueueCommand.RETRY -> if (state in RETRYABLE) copy(state = JobState.NOT_STARTED) else null
        QueueCommand.SKIP -> if (state != JobState.SUCCESSFUL) copy(skipped = true) else null
        QueueCommand.UNSKIP -> if (state != JobState.SUCCESSFUL) copy(skipped = false) else null
        QueueCommand.RESET -> if (state != JobState.SUCCESSFUL) startedOver().copy(state = JobState.NOT_STARTED) else null
    }

    /** Cancel and reset start the job over, as in the old app (analysis/04 1.3): no resume data, no finished steps. */
    private fun startedOver() = copy(resumeData = null, videoId = null, doneSteps = emptySet(), notice = null)

    companion object {
        private val BUSY = setOf(JobState.RUNNING, JobState.BROKE, JobState.QUOTA_REACHED)
        private val RETRYABLE = setOf(JobState.ERROR, JobState.CANCELED)
        private val CANCELABLE = JobState.entries.toSet() - setOf(JobState.SUCCESSFUL, JobState.CANCELED)

        /**
         * The entry takes the account of its template when it is created and keeps it (spec/06 rule 1).
         * The empty default template is not stored, so its entry has no template (DEC Q24c).
         */
        fun forTemplate(template: Template, videoFile: String) =
            QueueEntry(template.accountId, template.id.takeIf { it != Template.EMPTY_ID }, videoFile)
    }
}
