package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.ArchiveService
import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.PermissionEnforcement
import ink.stroh.stfuok.core.application.QueueService
import ink.stroh.stfuok.core.application.UploadRoutine
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.BandwidthLimit
import ink.stroh.stfuok.core.domain.JobError
import ink.stroh.stfuok.core.domain.JobNotice
import ink.stroh.stfuok.core.domain.DetailField
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.QueueCommand
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.domain.ResumeData
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.UploadRetry
import ink.stroh.stfuok.core.domain.UploadStep
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.inbound.BandwidthLimitPort
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CallerKind
import ink.stroh.stfuok.core.port.inbound.EditDetails
import ink.stroh.stfuok.core.port.inbound.Enqueue
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.MoveDirection
import ink.stroh.stfuok.core.port.inbound.MoveQueueEntry
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.ExecuteQueueCommand
import ink.stroh.stfuok.core.port.inbound.Permission
import ink.stroh.stfuok.core.port.inbound.QueueQuery
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.StepOutcome
import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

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
    private val routine = routine()
    private val queueService = QueueService(queue, InMemoryTemplateRepository(Template(TemplateId(1), TestAccounts.A.id)), events, testVideoQueuing(queue, events), FakeThumbnailPreview())

    @Test
    fun startingRunsTheVideoStepOfTheFirstJob() {
        val entry = queued("/videos/a.mp4")
        queued("/videos/b.mp4")

        routine.start()

        assertEquals(listOf("VIDEO /videos/a.mp4 account-a"), requests())
        assertEquals(JobState.RUNNING, state(entry.id))
    }

    /** DEC N3: the routine takes the next job in the order the user set by moving entries. */
    @Test
    fun theRoutineTakesTheFirstJobOfTheMovedOrder() {
        queued("/videos/a.mp4")
        val moved = queued("/videos/b.mp4")
        queueService.move(CallerContext.LOCAL_DESKTOP, MoveQueueEntry(moved.id, moved.version, MoveDirection.UP)).orFail()

        routine.start()

        assertEquals(listOf("VIDEO /videos/b.mp4 account-a"), requests())
    }

    /** DEC Q33a: video, thumbnail, details, playlist; the playlist service is disabled in v1. */
    @Test
    fun theStepsRunInOrderAndTheFinishedJobGoesToTheArchive() {
        fs.file("/videos/a.jpg")
        val entry = queued("/videos/a.mp4", VideoDetails(thumbnail = "/videos/a.jpg", playlistId = "PL1"))
        routine.start()

        uploads.finish(StepOutcome.Succeeded("vid-1"))
        repeat(3) { uploads.finish(StepOutcome.Succeeded()) }

        assertEquals(listOf("VIDEO", "THUMBNAIL", "DETAILS", "PLAYLIST"), uploads.requests.map { it.step.name })
        assertEquals(JobState.SUCCESSFUL, queue.find(entry.id)?.state) // stays in the queue (DEC Q253)
        assertEquals(listOf("/videos/a.mp4"), archive.query(null, PageRequest(0, 10)).items.map { it.videoFile })
    }

    @Test
    fun theVideoIdOfTheVideoStepGoesToTheLaterSteps() {
        val entry = queued("/videos/a.mp4")
        routine.start()

        uploads.finish(StepOutcome.Succeeded("vid-1"))

        assertEquals(listOf(null, "vid-1"), uploads.requests.map { it.videoId })
        assertEquals("vid-1", queue.find(entry.id)!!.videoId)
    }

    /** SC16 (a), SC17: after the insert the details step sends every field, like the old app's update after each upload. */
    @Test
    fun theDetailsStepAfterTheVideoStepSendsEveryField() {
        queued("/videos/a.mp4")
        routine.start()

        uploads.finish(StepOutcome.Succeeded("vid-1"))

        assertEquals(UploadStep.DETAILS, uploads.running!!.step)
        assertEquals(DetailField.entries.toSet(), uploads.running!!.changedDetails)
    }

    /** SC17: an edit after the details step ran sends only the edited fields; the others are on YouTube already. */
    @Test
    fun aDetailsStepAfterAnEditSendsOnlyTheEditedFields() {
        val entry = queued("/videos/a.mp4", VideoDetails(playlistId = "PL1"))
        routine.start()
        uploads.finish(StepOutcome.Succeeded("vid-1"))
        uploads.finish(StepOutcome.Succeeded())

        edit(entry.id) { it.copy(title = "New", tags = listOf("neu")) }
        uploads.finish(StepOutcome.Succeeded())

        assertEquals(UploadStep.DETAILS, uploads.running!!.step)
        assertEquals(setOf(DetailField.TITLE, DetailField.TAGS), uploads.running!!.changedDetails)
    }

    /** DEC Q33b, SC17: a field edited while the details step runs is sent again; the fields it sent unchanged are done. */
    @Test
    fun aFieldEditedWhileTheDetailsStepRunsIsSentAgainAlone() {
        val entry = queued("/videos/a.mp4")
        routine.start()
        uploads.finish(StepOutcome.Succeeded("vid-1"))

        edit(entry.id) { it.copy(title = "New") }
        uploads.finish(StepOutcome.Succeeded())

        assertEquals(UploadStep.DETAILS, uploads.running!!.step)
        assertEquals(setOf(DetailField.TITLE), uploads.running!!.changedDetails)
    }

    @Test
    fun aJobWithoutThumbnailSkipsTheThumbnailStep() {
        queued("/videos/a.mp4")
        routine.start()

        uploads.finish(StepOutcome.Succeeded("vid-1"))

        assertEquals(listOf("VIDEO", "DETAILS"), uploads.requests.map { it.step.name })
    }

    /** analysis/04 1.2: a missing thumbnail file counts as success, as in the old app. */
    @Test
    fun aMissingThumbnailFileSkipsTheThumbnailStep() {
        queued("/videos/a.mp4", VideoDetails(thumbnail = "/videos/gone.jpg"))
        routine.start()

        uploads.finish(StepOutcome.Succeeded("vid-1"))

        assertEquals(listOf("VIDEO", "DETAILS"), uploads.requests.map { it.step.name })
    }

    @Test
    fun aJobWithoutPlaylistEndsAfterTheDetailsStep() {
        val entry = queued("/videos/a.mp4")
        routine.start()

        uploads.finish(StepOutcome.Succeeded("vid-1"))
        uploads.finish(StepOutcome.Succeeded())

        assertEquals(listOf("VIDEO", "DETAILS"), uploads.requests.map { it.step.name })
        assertEquals(JobState.SUCCESSFUL, queue.find(entry.id)?.state) // stays in the queue (DEC Q253)
    }

    /** analysis/04 1.5: the same step runs again after 90 s; the pipeline does not start over. */
    @Test
    fun aFailedAttemptBreaksTheJobAndRunsTheSameStepAgainAfterTheWait() {
        val entry = queued("/videos/a.mp4")
        routine.start()
        uploads.finish(StepOutcome.Succeeded("vid-1"))

        uploads.finish(StepOutcome.Failed("network"))
        val broke = state(entry.id)
        scheduler.advance(Duration.ofSeconds(89))
        val early = uploads.requests.size
        scheduler.advance(Duration.ofSeconds(1))

        assertEquals(listOf<Any>(JobState.BROKE, 2, JobState.RUNNING), listOf(broke, early, state(entry.id)))
        assertEquals(listOf("VIDEO", "DETAILS", "DETAILS"), uploads.requests.map { it.step.name })
    }

    /** DEC Q143: a broken job tells when it tries again, until it runs again. */
    @Test
    fun aBrokenJobTellsWhenItRunsAgain() {
        val entry = queued("/videos/a.mp4")
        routine.start()

        uploads.finish(StepOutcome.Failed("network"))
        val waiting = queue.find(entry.id)!!.retryAt
        scheduler.advance(Duration.ofSeconds(90))

        assertEquals(clock.instant(), waiting)
        assertNull(queue.find(entry.id)!!.retryAt)
    }

    /** ADD 5: up to 10 attempts with a 90 s wait, then the job needs attention. */
    @Test
    fun aStepThatFailsTenTimesEndsTheJobWithAnError() {
        val entry = queued("/videos/a.mp4")
        routine.start()

        repeat(10) {
            uploads.finish(StepOutcome.Failed("network"))
            scheduler.advance(Duration.ofSeconds(90))
        }

        assertEquals(10, uploads.requests.size)
        assertEquals(JobState.ERROR to JobError.UPLOAD_FAILED, queue.find(entry.id)!!.let { it.state to it.error })
    }

    /** DEC Q33e, SC3: confirmed bytes that grew reset the counter; the old app meant this but never measured it. */
    @Test
    fun progressDuringAnAttemptResetsTheAttemptCounter() {
        val entry = queued("/videos/a.mp4")
        val threeAttempts = routine(UploadRetry(maxAttempts = 3))
        threeAttempts.start()
        fun failAndWait(progress: Long? = null) {
            progress?.let { uploads.progress(it) }
            uploads.finish(StepOutcome.Failed("network"))
            scheduler.advance(Duration.ofSeconds(90))
        }

        failAndWait()
        failAndWait()
        failAndWait(progress = 1000)
        failAndWait()
        val afterReset = state(entry.id)
        failAndWait()

        assertEquals(listOf(JobState.RUNNING, JobState.ERROR), listOf(afterReset, state(entry.id)))
    }

    /** ADD 5, analysis/04 3.2: 14:20 in Los Angeles (22:20 UTC), r = 17: the step runs again at 00:17 there (08:17 UTC). */
    @Test
    fun aQuotaErrorWaitsUntilTheNextMidnightInLosAngelesPlusARandomDelay() {
        moveClockTo("2026-01-15T22:20:00Z")
        val entry = queued("/videos/a.mp4")
        routine.start()

        uploads.finish(StepOutcome.QuotaExceeded)
        val waiting = state(entry.id)
        moveClockTo("2026-01-16T08:16:59Z")
        val early = uploads.requests.size
        scheduler.advance(Duration.ofSeconds(1))

        assertEquals(listOf<Any>(JobState.QUOTA_REACHED, 1, 2, JobState.RUNNING), listOf(waiting, early, uploads.requests.size, state(entry.id)))
    }

    /** DEC Q143: a job waiting for the quota tells when it tries again. */
    @Test
    fun aJobWaitingForTheQuotaTellsWhenItRunsAgain() {
        moveClockTo("2026-01-15T22:20:00Z")
        val entry = queued("/videos/a.mp4")
        routine.start()

        uploads.finish(StepOutcome.QuotaExceeded)
        val waiting = queue.find(entry.id)!!.retryAt
        moveClockTo("2026-01-16T08:17:00Z")

        assertEquals(Instant.parse("2026-01-16T08:17:00Z"), waiting)
        assertNull(queue.find(entry.id)!!.retryAt)
    }

    /** Daylight saving time starts in Los Angeles on 2026-03-08, so the next midnight there is 07:00 UTC, not 08:00. */
    @Test
    fun theQuotaWaitFollowsDaylightSavingTimeInLosAngeles() {
        moveClockTo("2026-03-08T12:00:00Z")
        queued("/videos/a.mp4")
        routine.start()

        uploads.finish(StepOutcome.QuotaExceeded)
        moveClockTo("2026-03-09T07:16:59Z")
        val early = uploads.requests.size
        scheduler.advance(Duration.ofSeconds(1))

        assertEquals(listOf(1, 2), listOf(early, uploads.requests.size))
    }

    /** DEC Q33e, analysis/04 1.5: a quota wait counts as an attempt. */
    @Test
    fun quotaWaitsUseUpTheAttempts() {
        val entry = queued("/videos/a.mp4")
        routine(UploadRetry(maxAttempts = 2)).start()

        uploads.finish(StepOutcome.QuotaExceeded)
        scheduler.advance(Duration.ofDays(1))
        uploads.finish(StepOutcome.QuotaExceeded)

        assertEquals(JobState.ERROR to JobError.UPLOAD_FAILED, queue.find(entry.id)!!.let { it.state to it.error })
    }

    /** DEC Q33e: a failed authorization is not retried. */
    @Test
    fun aFailedAuthorizationEndsTheJobWithAnErrorAtOnce() {
        val entry = queued("/videos/a.mp4")
        routine.start()

        uploads.finish(StepOutcome.AuthorizationFailed("token revoked"))
        scheduler.advance(Duration.ofMinutes(10))

        assertEquals(JobState.ERROR to JobError.AUTHORIZATION_FAILED, queue.find(entry.id)!!.let { it.state to it.error })
        assertEquals(1, uploads.requests.size)
    }

    /** analysis/04 1.4: one job at a time; when one ends, the next one starts. */
    @Test
    fun theNextJobStartsWhenOneEndsWithAnError() {
        queued("/videos/a.mp4")
        queued("/videos/b.mp4")
        routine.start()

        uploads.finish(StepOutcome.AuthorizationFailed("token revoked"))

        assertEquals(listOf("VIDEO /videos/a.mp4 account-a", "VIDEO /videos/b.mp4 account-a"), requests())
    }

    /**
     * DEC Q48 (changes Q33h): a job whose file is missing at its turn fails with VIDEO_FILE_MISSING and the next one
     * starts. Deliberate difference: the old app let it wait (analysis/04 1.4).
     */
    @Test
    fun anEntryWhoseFileIsMissingAtItsTurnFails() {
        val missing = queue.add(QueueEntry(TestAccounts.A.id, null, "/videos/gone.mp4"))
        queued("/videos/b.mp4")

        routine.start()

        assertEquals(listOf("VIDEO /videos/b.mp4 account-a"), requests())
        assertEquals(JobState.ERROR to JobError.VIDEO_FILE_MISSING, queue.find(missing.id)?.let { it.state to it.error })
    }

    /** DEC Q48: a missing file is noticed only at the job's turn; until then the job waits untouched. */
    @Test
    fun aMissingFileFurtherBackIsNotTouchedBeforeItsTurn() {
        queued("/videos/a.mp4")
        val later = queue.add(QueueEntry(TestAccounts.A.id, null, "/videos/gone.mp4"))

        routine.start()

        assertEquals(JobState.NOT_STARTED, state(later.id))
    }

    @Test
    fun aJobQueuedWhileTheRoutineIsIdleStartsAndOneQueuedWhileItIsBusyWaits() {
        routine.start()

        enqueue("/videos/a.mp4")
        enqueue("/videos/b.mp4")

        assertEquals(listOf("VIDEO /videos/a.mp4 account-a"), requests())
    }

    /** spec/06 rule 7, DEC Q33f: a quota wait holds back only the jobs of the same account. */
    @Test
    fun whileAnAccountWaitsForQuotaOtherAccountsUploadAndItsOwnJobsWait() {
        moveClockTo("2026-01-15T22:20:00Z")
        queued("/videos/a1.mp4")
        val a2 = queued("/videos/a2.mp4")
        queued("/videos/b1.mp4", account = TestAccounts.B.id)
        routine.start()

        uploads.finish(StepOutcome.QuotaExceeded)
        uploads.finish(StepOutcome.Succeeded("vid-b"))
        uploads.finish(StepOutcome.Succeeded())
        val whileWaiting = requests()
        moveClockTo("2026-01-16T08:17:00Z")

        assertEquals(listOf("VIDEO /videos/a1.mp4 account-a", "VIDEO /videos/b1.mp4 account-b", "DETAILS /videos/b1.mp4 account-b"), whileWaiting)
        assertEquals("VIDEO /videos/a1.mp4 account-a", requests().last())
        assertEquals(JobState.NOT_STARTED, state(a2.id))
    }

    /** DEC Q33h: a paused job frees the slot; resume data stays (C8 uses it). */
    @Test
    fun pausingCancelsTheRunningStepAndTheNextJobStarts() {
        val a = queued("/videos/a.mp4")
        queued("/videos/b.mp4")
        routine.start()
        uploads.finish(StepOutcome.Succeeded("vid-a"))

        execute(a.id, QueueCommand.PAUSE)

        assertEquals(listOf("DETAILS /videos/a.mp4"), uploads.cancelled.map { "${it.step} ${it.videoFile}" })
        assertEquals(JobState.PAUSED, state(a.id))
        assertEquals("VIDEO /videos/b.mp4 account-a", requests().last())
    }

    /** DEC W2: clearing the queue stops the running upload; nothing of it or the others is uploaded afterwards. */
    @Test
    fun clearingTheQueueStopsTheRunningUpload() {
        queued("/videos/a.mp4")
        queued("/videos/b.mp4")
        routine.start()

        queueService.clear(CallerContext.LOCAL_DESKTOP, ink.stroh.stfuok.core.port.inbound.ClearQueue(TestAccounts.A.id)).orFail()

        assertEquals(listOf("VIDEO /videos/a.mp4"), uploads.cancelled.map { "${it.step} ${it.videoFile}" })
        assertEquals(1, uploads.requests.size)
    }

    /** DEC Q33h: a continued job goes on at the step where it stopped. */
    @Test
    fun aContinuedJobGoesOnAtTheStepWhereItStopped() {
        val a = queued("/videos/a.mp4")
        routine.start()
        uploads.finish(StepOutcome.Succeeded("vid-a"))
        execute(a.id, QueueCommand.PAUSE)

        execute(a.id, QueueCommand.CONTINUE)

        assertEquals(listOf("VIDEO", "DETAILS", "DETAILS"), uploads.requests.map { it.step.name })
        assertEquals("vid-a", uploads.requests.last().videoId)
    }

    @Test
    fun cancellingStopsTheRunningStepClearsTheResumeDataAndTheNextJobStarts() {
        val a = queued("/videos/a.mp4")
        queue.update(queue.find(a.id)!!.copy(resumeData = ResumeData("handle", 10, 100, Instant.EPOCH, Instant.EPOCH)))
        queued("/videos/b.mp4")
        routine.start()

        execute(a.id, QueueCommand.CANCEL)

        assertEquals(listOf("VIDEO /videos/a.mp4"), uploads.cancelled.map { "${it.step} ${it.videoFile}" })
        assertEquals(JobState.CANCELED to null, queue.find(a.id)!!.let { it.state to it.resumeData })
        assertEquals("VIDEO /videos/b.mp4 account-a", requests().last())
    }

    @Test
    fun aJobPausedDuringTheRetryWaitStaysPaused() {
        val a = queued("/videos/a.mp4")
        routine.start()
        uploads.finish(StepOutcome.Failed("network"))

        execute(a.id, QueueCommand.PAUSE)
        scheduler.advance(Duration.ofSeconds(90))

        assertEquals(JobState.PAUSED, state(a.id))
        assertEquals(1, uploads.requests.size)
    }

    @Test
    fun aJobCancelledDuringTheQuotaWaitStaysCancelled() {
        val a = queued("/videos/a.mp4")
        routine.start()
        uploads.finish(StepOutcome.QuotaExceeded)

        execute(a.id, QueueCommand.CANCEL)
        scheduler.advance(Duration.ofDays(1))

        assertEquals(JobState.CANCELED, state(a.id))
        assertEquals(0, scheduler.pendingTasks)
    }

    /** The running job can resume later (spec/05); nothing starts while the routine is stopped. */
    @Test
    fun stoppingInterruptsTheRunningJobAndStartsNothingMore() {
        val a = queued("/videos/a.mp4")
        routine.start()
        uploads.finish(StepOutcome.Succeeded("vid-a"))

        routine.stop()
        enqueue("/videos/b.mp4")

        assertEquals(listOf("DETAILS /videos/a.mp4"), uploads.cancelled.map { "${it.step} ${it.videoFile}" })
        assertEquals(JobState.INTERRUPTED, state(a.id))
        assertEquals(2, uploads.requests.size)
    }

    /** spec/06 rule 7: a failed authorization of one account never stops the jobs of another. */
    @Test
    fun aFailedAuthorizationOfOneAccountDoesNotStopAnother() {
        queued("/videos/a.mp4")
        val b = queued("/videos/b.mp4", account = TestAccounts.B.id)
        routine.start()

        uploads.finish(StepOutcome.AuthorizationFailed("token revoked"))
        uploads.finish(StepOutcome.Succeeded("vid-b"))
        uploads.finish(StepOutcome.Succeeded())

        assertEquals(JobState.SUCCESSFUL, queue.find(b.id)?.state) // stays in the queue (DEC Q253)
        assertEquals(listOf("/videos/b.mp4"), archive.query(null, PageRequest(0, 10)).items.map { it.videoFile })
    }

    /**
     * analysis/04 1.7, DEC Q33b: edits during the run re-run the affected steps after the pipeline, also the step that
     * ran with the old details; a step still to come runs once with the new ones.
     */
    @Test
    fun editsDuringTheRunReRunTheAffectedStepsAfterThePipeline() {
        fs.file("/videos/a.jpg")
        fs.file("/videos/b.jpg")
        val entry = queued("/videos/a.mp4", VideoDetails(thumbnail = "/videos/a.jpg", playlistId = "PL1"))
        routine.start()
        uploads.finish(StepOutcome.Succeeded("vid-1"))
        uploads.finish(StepOutcome.Succeeded())

        edit(entry.id) { it.copy(thumbnail = "/videos/b.jpg", title = "New", playlistId = "PL2") }
        repeat(4) { uploads.finish(StepOutcome.Succeeded()) }

        assertEquals(
            listOf("VIDEO", "THUMBNAIL", "DETAILS", "PLAYLIST PL2", "THUMBNAIL", "DETAILS New"),
            uploads.requests.map { "${it.step} ${if (it.step == UploadStep.PLAYLIST) it.details.playlistId else ""}${if (it.step == UploadStep.DETAILS) it.details.title else ""}".trim() },
        )
        assertEquals(JobState.SUCCESSFUL, queue.find(entry.id)?.state) // stays in the queue (DEC Q253)
    }

    /** analysis/04 1.7: the old app ran only the edited step of an unstarted job; now the edit changes only its data. */
    @Test
    fun anEditOfAJobThatHasNotStartedChangesOnlyItsData() {
        val entry = queued("/videos/a.mp4")

        edit(entry.id) { it.copy(title = "New") }
        routine.start()

        assertEquals(listOf("VIDEO /videos/a.mp4 account-a"), requests())
        assertEquals("New", uploads.requests.single().details.title)
    }

    /** spec/05, DEC Q34a-c: every confirmed chunk stores the handle with the fingerprint taken at the start. */
    @Test
    fun eachProgressOfTheVideoStepStoresTheResumeData() {
        val a = queued("/videos/a.mp4")
        fs.file("/videos/a.mp4", size = 1000, lastModified = Instant.parse("2026-01-02T03:04:05Z"))
        routine.start()
        fs.file("/videos/a.mp4", size = 2000, lastModified = Instant.parse("2026-02-02T00:00:00Z"))

        uploads.progress(250, "session-1")

        assertEquals(
            ResumeData("session-1", 250, 1000, Instant.parse("2026-01-02T03:04:05Z"), clock.instant()),
            queue.find(a.id)!!.resumeData,
        )
    }

    /** DEC Q252: storing the resume data keeps the entry's version, so the user can edit it during the upload. */
    @Test
    fun progressKeepsTheVersionOfTheEntry() {
        val a = queued("/videos/a.mp4")
        fs.file("/videos/a.mp4", size = 1000)
        routine.start()
        val before = queue.find(a.id)!!.version

        uploads.progress(250, "session-1")

        assertEquals(before, queue.find(a.id)!!.version)
    }

    /** DEC Q251: bytes sent but not yet confirmed are announced; they store nothing and are no progress of the attempt. */
    @Test
    fun sentBytesAreAnnouncedOnly() {
        val a = queued("/videos/a.mp4")
        fs.file("/videos/a.mp4", size = 1000)
        val received = mutableListOf<Event>()
        events.subscribe(CallerContext.LOCAL_DESKTOP) { received += it }
        routine.start()

        uploads.sent(600)

        assertEquals("600", received.single { it.type == EventType.UPLOAD_PROGRESS }.data["confirmedBytes"])
        assertNull(queue.find(a.id)!!.resumeData)
    }

    /** DEC Q34d: progress is announced with bytes and file size, never with the handle (spec/05). */
    @Test
    fun progressIsAnnouncedWithoutTheHandle() {
        queued("/videos/a.mp4")
        fs.file("/videos/a.mp4", size = 1000)
        val received = mutableListOf<Event>()
        events.subscribe(CallerContext.LOCAL_DESKTOP) { received += it }
        routine.start()

        uploads.progress(250, "session-1")

        val progress = received.single { it.type == EventType.UPLOAD_PROGRESS }
        assertEquals(mapOf("videoFile" to "/videos/a.mp4", "confirmedBytes" to "250", "fileSize" to "1000"), progress.data)
        assertFalse("session-1" in received.toString())
    }

    /** DEC C3: the handle of a session that just started is stored, but 0 bytes are no progress to announce (Q54). */
    @Test
    fun aSessionStartedWithoutBytesIsStoredButNotAnnounced() {
        val a = queued("/videos/a.mp4")
        fs.file("/videos/a.mp4", size = 1000, lastModified = Instant.parse("2026-01-02T03:04:05Z"))
        val received = mutableListOf<Event>()
        events.subscribe(CallerContext.LOCAL_DESKTOP) { received += it }
        routine.start()

        uploads.progress(0, "session-1")

        assertEquals(ResumeData("session-1", 0, 1000, Instant.parse("2026-01-02T03:04:05Z"), clock.instant()), queue.find(a.id)!!.resumeData)
        assertEquals(emptyList(), received.filter { it.type == EventType.UPLOAD_PROGRESS })
    }

    /** analysis/04, DEC Q34h: a finished video upload leaves no handle that could be resumed again. */
    @Test
    fun aFinishedVideoStepClearsTheResumeData() {
        val a = queued("/videos/a.mp4")
        routine.start()
        uploads.progress(250, "session-1")

        uploads.finish(StepOutcome.Succeeded("vid-1"))

        assertNull(queue.find(a.id)!!.resumeData)
    }

    /** spec/05: a temporary failure continues the session instead of starting over. */
    @Test
    fun aRetryContinuesTheStoredSession() {
        queued("/videos/a.mp4")
        routine.start()
        uploads.progress(250, "session-1")
        uploads.finish(StepOutcome.Failed("timeout"))

        scheduler.advance(Duration.ofSeconds(90))

        assertEquals(listOf(null, "session-1"), uploads.requests.map { it.resumeHandle })
    }

    /** spec/05: pause and continue by the user resume the session. */
    @Test
    fun aContinuedJobContinuesTheStoredSession() {
        val a = queued("/videos/a.mp4")
        routine.start()
        uploads.progress(250, "session-1")

        execute(a.id, QueueCommand.PAUSE)
        execute(a.id, QueueCommand.CONTINUE)

        assertEquals(listOf(null, "session-1"), uploads.requests.map { it.resumeHandle })
    }

    /** spec/05, DEC Q34e: a job left busy by a crash resumes its session when the routine runs again (R5). */
    @Test
    fun aJobLeftBusyByACrashResumesItsSessionOnTheFirstStart() {
        val a = queued("/videos/a.mp4")
        queue.update(queue.find(a.id)!!.copy(state = JobState.RUNNING, resumeData = ResumeData("session-1", 250, 100, Instant.EPOCH, Instant.EPOCH)))

        routine.start()

        assertEquals(listOf("session-1"), uploads.requests.map { it.resumeHandle })
        assertEquals(JobState.RUNNING, state(a.id))
    }

    /** Fixes R2 of analysis/04: the old app uploaded the video again when a later step was interrupted. */
    @Test
    fun aJobInterruptedAfterItsVideoStepGoesOnWithTheNextStep() {
        val a = queued("/videos/a.mp4")
        queue.update(queue.find(a.id)!!.copy(state = JobState.RUNNING, videoId = "vid-1", doneSteps = setOf(UploadStep.VIDEO)))

        routine.start()

        assertEquals(listOf("DETAILS vid-1"), uploads.requests.map { "${it.step} ${it.videoId}" })
    }

    /** spec/05: a changed file never resumes the old session; it starts over, with a notice, never a failure. */
    @Test
    fun aChangedFileStartsTheUploadOver() {
        val a = queued("/videos/a.mp4")
        queue.update(queue.find(a.id)!!.copy(state = JobState.INTERRUPTED, resumeData = ResumeData("session-1", 250, 100, Instant.EPOCH, Instant.EPOCH)))
        fs.file("/videos/a.mp4", size = 100, lastModified = Instant.parse("2026-01-01T09:00:00Z"))

        routine.start()

        assertEquals(listOf<String?>(null), uploads.requests.map { it.resumeHandle })
        assertEquals(JobNotice.RESTARTED_FILE_CHANGED to null, queue.find(a.id)!!.let { it.notice to it.resumeData })
    }

    /** spec/05: an expired or unknown session starts over at once, with a notice, never a failure. */
    @Test
    fun anExpiredSessionStartsTheUploadOverAtOnce() {
        val a = queued("/videos/a.mp4")
        queue.update(queue.find(a.id)!!.copy(state = JobState.INTERRUPTED, resumeData = ResumeData("session-1", 250, 100, Instant.EPOCH, Instant.EPOCH)))
        routine.start()

        uploads.finish(StepOutcome.SessionExpired)

        assertEquals(listOf("session-1", null), uploads.requests.map { it.resumeHandle })
        assertEquals(Triple(JobState.RUNNING, JobNotice.RESTARTED_SESSION_EXPIRED, null), queue.find(a.id)!!.let { Triple(it.state, it.notice, it.resumeData) })
    }

    /** DEC Q34g: starting over after an expired session is not a failed attempt. */
    @Test
    fun anExpiredSessionIsNotAnAttempt() {
        val a = queued("/videos/a.mp4")
        routine(UploadRetry(maxAttempts = 2)).start()

        uploads.finish(StepOutcome.SessionExpired)
        uploads.finish(StepOutcome.Failed("timeout"))

        assertEquals(JobState.BROKE, state(a.id))
    }

    /** spec/05, fixes R3: an upload finished on the server whose answer was lost completes once, no second video. */
    @Test
    fun aResumedUploadThatHadAlreadyFinishedCompletesWithoutASecondVideo() {
        val a = queued("/videos/a.mp4")
        queue.update(queue.find(a.id)!!.copy(state = JobState.INTERRUPTED, resumeData = ResumeData("session-1", 100, 100, Instant.EPOCH, Instant.EPOCH)))
        routine.start()

        uploads.finish(StepOutcome.Succeeded("vid-1"))
        uploads.finish(StepOutcome.Succeeded())

        assertEquals(listOf("VIDEO session-1 null", "DETAILS null vid-1"), uploads.requests.map { "${it.step} ${it.resumeHandle} ${it.videoId}" })
        assertEquals(JobState.SUCCESSFUL, queue.find(a.id)?.state) // stays in the queue (DEC Q253)
    }

    /** DEC Q34h: a cancelled job that is reset uploads anew; the old session is never resumed. */
    @Test
    fun aCancelledAndResetJobNeverResumesItsOldSession() {
        val a = queued("/videos/a.mp4")
        routine.start()
        uploads.progress(250, "session-1")

        execute(a.id, QueueCommand.CANCEL)
        execute(a.id, QueueCommand.RESET)

        assertEquals(listOf<String?>(null, null), uploads.requests.map { it.resumeHandle })
    }

    /** DEC Q34h: a quick pause and continue stops the running session before it is resumed, never two at once. */
    @Test
    fun aSessionIsStoppedBeforeTheSameJobResumesIt() {
        val a = queued("/videos/a.mp4")
        routine.start()
        uploads.progress(250, "session-1")
        val first = uploads.running

        execute(a.id, QueueCommand.PAUSE)
        execute(a.id, QueueCommand.CONTINUE)

        assertEquals(listOf(first), uploads.cancelled)
        assertEquals(uploads.requests.last(), uploads.running)
        assertEquals(2, uploads.requests.size)
    }

    /** spec/05: the handle never shows in events, the entry view or the text form of the entry and requests. */
    @Test
    fun theResumeHandleNeverShowsDuringARun() {
        val a = queued("/videos/a.mp4")
        val received = mutableListOf<Event>()
        events.subscribe(CallerContext.LOCAL_DESKTOP) { received += it }
        routine.start()
        uploads.progress(250, "secret-session-1")
        uploads.finish(StepOutcome.Failed("timeout"))
        scheduler.advance(Duration.ofSeconds(90))
        uploads.finish(StepOutcome.SessionExpired)
        uploads.progress(10, "secret-session-2")

        val shown = received.toString() + queueService.list(CallerContext.LOCAL_DESKTOP, QueueQuery()).orFail().items +
            queue.find(a.id) + uploads.requests

        assertFalse("secret-session" in shown, shown)
        assertEquals("secret-session-2", queue.find(a.id)!!.resumeData!!.resumeHandle)
    }

    /** analysis/04 1.6, DEC Q37: the one global limit applies to the video and thumbnail uploads. */
    @Test
    fun theLimitIsPassedToTheVideoAndThumbnailSteps() {
        fs.file("/videos/a.jpg")
        queued("/videos/a.mp4", VideoDetails(thumbnail = "/videos/a.jpg"))
        routine.setBandwidthLimit(CallerContext.LOCAL_DESKTOP, BandwidthLimit(enabled = true, bytesPerSecond = 500_000)).orFail()
        routine.start()

        uploads.finish(StepOutcome.Succeeded("vid-1"))
        uploads.finish(StepOutcome.Succeeded())

        assertEquals(listOf<Long?>(500_000, 500_000, null), uploads.requests.map { it.bandwidthLimit })
    }

    /** DEC Q36: off with 1,000,000 B/s at every start; switching it off keeps the value. */
    @Test
    fun theLimitStartsOffAndKeepsItsValueWhenSwitchedOff() {
        val caller = CallerContext.LOCAL_DESKTOP
        val initial = routine.bandwidthLimit(caller).orFail()

        routine.setBandwidthLimit(caller, BandwidthLimit(enabled = false, bytesPerSecond = 250_000)).orFail()
        queued("/videos/a.mp4")
        routine.start()

        assertEquals(BandwidthLimit(enabled = false, bytesPerSecond = 1_000_000), initial)
        assertEquals(BandwidthLimit(enabled = false, bytesPerSecond = 250_000), routine.bandwidthLimit(caller).orFail())
        assertNull(uploads.requests.single().bandwidthLimit)
    }

    /** DEC Q41: a limit below 1 byte per second is set as 1, never refused (0 would stop every upload). */
    @Test
    fun aLimitBelowOneIsSetAsOne() {
        val caller = CallerContext.LOCAL_DESKTOP

        val results = listOf(0L, -1L).map { routine.setBandwidthLimit(caller, BandwidthLimit(enabled = true, bytesPerSecond = it)).orFail() }

        assertEquals(List(2) { BandwidthLimit(enabled = true, bytesPerSecond = 1) }, results)
        assertEquals(BandwidthLimit(enabled = true, bytesPerSecond = 1), routine.bandwidthLimit(caller).orFail())
    }

    /** DEC Q38: like the old app, a change applies at once to the running upload, but never to other steps. */
    @Test
    fun aChangedLimitAppliesAtOnceToTheRunningUpload() {
        val caller = CallerContext.LOCAL_DESKTOP
        queued("/videos/a.mp4")
        routine.start()

        routine.setBandwidthLimit(caller, BandwidthLimit(enabled = true, bytesPerSecond = 300_000)).orFail()
        val whileOn = uploads.runningLimit
        routine.setBandwidthLimit(caller, BandwidthLimit(enabled = false, bytesPerSecond = 300_000)).orFail()
        val whileOff = uploads.runningLimit
        uploads.finish(StepOutcome.Succeeded("vid-1"))
        routine.setBandwidthLimit(caller, BandwidthLimit(enabled = true, bytesPerSecond = 300_000)).orFail()

        assertEquals(listOf<Long?>(300_000, null, null), listOf(whileOn, whileOff, uploads.runningLimit))
        assertEquals(UploadStep.DETAILS, uploads.running!!.step)
    }

    /** spec/09: a reader may see the limit but not change it. */
    @Test
    fun onlyACallerWhoMayChangeTheConfigurationSetsTheLimit() {
        val port = PermissionEnforcement.protect(BandwidthLimitPort::class.java, routine)
        val reader = CallerContext(CallerKind.WEB_CLIENT, setOf(Permission.READ))

        val denied = port.setBandwidthLimit(reader, BandwidthLimit(enabled = true, bytesPerSecond = 300_000))

        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("CHANGE_CONFIGURATION"))), denied)
        assertEquals(BandwidthLimit(), port.bandwidthLimit(reader).orFail())
    }

    private fun routine(retry: UploadRetry = UploadRetry()) =
        UploadRoutine(queue, uploads, fs, scheduler, clock, random, events, ArchiveService(queue, archive, events, clock, FakeTransactions(), testVideoQueuing(queue, events)), testPostUploadActions(fs, events), testNotifications(), retry)

    /** Moves the test clock (and runs what is due on the way) to [instant]. */
    private fun moveClockTo(instant: String) = scheduler.advance(Duration.between(clock.instant(), Instant.parse(instant)))

    private fun execute(id: QueueEntryId, command: QueueCommand) {
        queueService.execute(CallerContext.LOCAL_DESKTOP, ExecuteQueueCommand(id, queue.find(id)!!.version, command)).orFail()
    }

    private fun edit(id: QueueEntryId, change: (VideoDetails) -> VideoDetails) {
        val entry = queue.find(id)!!
        queueService.editDetails(CallerContext.LOCAL_DESKTOP, EditDetails(id, entry.version, change(entry.details))).orFail()
    }

    private fun enqueue(file: String) {
        fs.file(file)
        queueService.enqueue(CallerContext.LOCAL_DESKTOP, Enqueue(file, TemplateId(1))).orFail()
    }

    /** analysis/03 Y10: like a missing playlist, an empty playlist id skips the playlist step. */
    @Test
    fun anEmptyPlaylistIdSkipsThePlaylistStep() {
        queued("/videos/a.mp4", VideoDetails(playlistId = " "))
        routine.start()

        uploads.finish(StepOutcome.Succeeded("vid-1"))
        uploads.finish(StepOutcome.Succeeded())

        assertEquals(listOf("VIDEO", "DETAILS"), uploads.requests.map { it.step.name })
    }

    /**
     * DEC Q51: a playlist changed after the video was added adds it to the new one; nothing removes it from the old
     * one, and changing back adds it there a second time, as in the old app.
     */
    @Test
    fun aChangedPlaylistAddsTheVideoAgainWithoutRemovingItFromTheOldOne() {
        val entry = queued("/videos/a.mp4", VideoDetails(playlistId = "PL1"))
        routine.start()
        uploads.finish(StepOutcome.Succeeded("vid-1"))
        uploads.finish(StepOutcome.Succeeded())

        edit(entry.id) { it.copy(playlistId = "PL2") }
        uploads.finish(StepOutcome.Succeeded())
        edit(entry.id) { it.copy(playlistId = "PL1") }
        repeat(2) { uploads.finish(StepOutcome.Succeeded()) }

        assertEquals(
            listOf("VIDEO", "DETAILS", "PLAYLIST PL1", "PLAYLIST PL2", "PLAYLIST PL1"),
            uploads.requests.map { "${it.step} ${if (it.step == UploadStep.PLAYLIST) it.details.playlistId else ""}".trim() },
        )
        assertEquals(JobState.SUCCESSFUL, queue.find(entry.id)?.state) // stays in the queue (DEC Q253)
    }

    /** ADD 6, DEC Q52: the playlist-service step stays skipped in version 1, even when the template asks for it. */
    @Test
    fun thePlaylistServiceStepIsSkippedEvenWhenTheTemplateAsksForIt() {
        val template = Template(
            TemplateId(7), TestAccounts.A.id, sendToPlaylistService = true, playlistServiceAccountId = 3,
            playlistServicePlaylistId = "PL-later", playlistServicePlaylistTitle = "Später",
        )
        fs.file("/videos/a.mp4")
        testVideoQueuing(queue, events, InMemoryTemplateRepository(template)).add(template, "/videos/a.mp4")
        routine.start()

        uploads.finish(StepOutcome.Succeeded("vid-1"))
        uploads.finish(StepOutcome.Succeeded())

        assertEquals(listOf("VIDEO", "DETAILS"), uploads.requests.map { it.step.name })
        assertEquals(listOf("/videos/a.mp4"), archive.query(null, PageRequest(0, 10)).items.map { it.videoFile })
    }

    /** DEC Q143: the UI shows which step runs; a step that is left out is not announced. */
    @Test
    fun eachStepThatRunsIsAnnounced() {
        val received = mutableListOf<Event>()
        events.subscribe(CallerContext.LOCAL_DESKTOP) { received += it }
        fs.file("/videos/a.jpg")
        val full = queued("/videos/a.mp4", VideoDetails(thumbnail = "/videos/a.jpg", playlistId = "PL1"))
        val plain = queued("/videos/b.mp4")
        routine.start()

        uploads.finish(StepOutcome.Succeeded("vid-1"))
        repeat(3) { uploads.finish(StepOutcome.Succeeded()) }
        uploads.finish(StepOutcome.Succeeded("vid-2"))
        uploads.finish(StepOutcome.Succeeded())

        val steps = received.filter { it.type == EventType.UPLOAD_STEP_STARTED }.map { "${it.entityId} ${it.data["step"]}" }
        assertEquals(
            listOf("VIDEO", "THUMBNAIL", "DETAILS", "PLAYLIST").map { "queueEntry:${full.id.value} $it" } +
                listOf("VIDEO", "DETAILS").map { "queueEntry:${plain.id.value} $it" },
            steps,
        )
    }

    /** DEC Q253, Q254: a finished upload edited later sends only the changed step, never the video again, and ends successful. */
    @Test
    fun anEditedSuccessfulUploadSendsOnlyTheChange() {
        val entry = queued("/videos/a.mp4", VideoDetails(playlistId = "PL1"))
        routine.start()
        uploads.finish(StepOutcome.Succeeded("vid-1"))
        repeat(2) { uploads.finish(StepOutcome.Succeeded()) }
        val successful = queue.find(entry.id)!!.state

        queueService.editDetails(CallerContext.LOCAL_DESKTOP, EditDetails(entry.id, queue.find(entry.id)!!.version, VideoDetails(title = "Neu", playlistId = "PL1"))).orFail()
        routine.start()
        uploads.finish(StepOutcome.Succeeded())

        assertEquals(JobState.SUCCESSFUL, successful)
        assertEquals(listOf("VIDEO", "DETAILS", "PLAYLIST", "DETAILS"), uploads.requests.map { it.step.name })
        assertEquals(JobState.SUCCESSFUL, queue.find(entry.id)?.state)
        assertEquals(1, archive.query(null, PageRequest(0, 10)).total)
    }

    private fun queued(file: String, details: VideoDetails = VideoDetails(), account: AccountId = TestAccounts.A.id): QueueEntry {
        fs.file(file)
        return queue.add(QueueEntry(account, null, file, details = details))
    }

    private fun requests() = uploads.requests.map { "${it.step} ${it.videoFile} ${it.accountId.value}" }

    private fun state(id: QueueEntryId) = queue.find(id)!!.state

    /** spec/05, DEC B4: a request YouTube rejects is not retried; the job ends with UPLOAD_FAILED at once. */
    @Test
    fun aRejectedStepEndsTheJobWithAnErrorAtOnce() {
        val entry = queued("/videos/a.mp4")
        routine.start()

        uploads.finish(StepOutcome.Rejected("invalid title"))
        scheduler.advance(Duration.ofMinutes(10))

        assertEquals(JobState.ERROR to JobError.UPLOAD_FAILED, queue.find(entry.id)!!.let { it.state to it.error })
        assertEquals(1, uploads.requests.size)
    }

    /** DEC Q104: a thumbnail that fails the check or that YouTube refuses ends the job with its own error, not retried. */
    @Test
    fun aRejectedThumbnailEndsTheJobWithThumbnailRejected() {
        fs.file("/videos/a.jpg")
        val entry = queued("/videos/a.mp4", VideoDetails(thumbnail = "/videos/a.jpg", playlistId = "PL1"))
        routine.start()
        uploads.finish(StepOutcome.Succeeded("vid-1"))

        uploads.finish(StepOutcome.Rejected("no JPEG or PNG"))
        scheduler.advance(Duration.ofMinutes(10))

        assertEquals(JobState.ERROR to JobError.THUMBNAIL_REJECTED, queue.find(entry.id)!!.let { it.state to it.error })
        assertEquals(listOf("VIDEO", "THUMBNAIL"), uploads.requests.map { it.step.name })
    }
}
