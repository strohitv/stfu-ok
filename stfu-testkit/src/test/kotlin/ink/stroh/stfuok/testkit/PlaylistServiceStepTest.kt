package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.ArchiveService
import ink.stroh.stfuok.core.application.QueueService
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.EditDetails
import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.domain.UploadRetry
import ink.stroh.stfuok.core.application.UploadRoutine
import ink.stroh.stfuok.core.domain.JobError
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.port.outbound.PlaylistTaskResult
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.outbound.StepOutcome
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

/** PS8 (DEC Q281, Q288, Q254, Q321-Q323): the upload step that hands the playlist to the playlist service. */
class PlaylistServiceStepTest {
    private val fs = InMemoryFileSystem()
    private val queue = InMemoryQueueRepository()
    private val archive = InMemoryArchiveRepository()
    private val clock = MutableClock()
    private val events = EventBus(clock)
    private val scheduler = ManualScheduler(clock)
    private val uploads = FakeUploadPort()
    private val tasks = FakePlaylistTaskPort().apply { link(TestAccounts.A.id.value) }
    private val routine = UploadRoutine(
        queue, uploads, fs, scheduler, clock, FixedRandom(17), events,
        ArchiveService(queue, archive, events, clock, FakeTransactions(), testVideoQueuing(queue, events)), testPostUploadActions(fs, events),
        testNotifications(), UploadRetry(), tasks,
    )

    private val queueService = QueueService(queue, InMemoryTemplateRepository(Template(TemplateId(1), TestAccounts.A.id)), events, testVideoQueuing(queue, events), FakeThumbnailPreview())

    private fun edit(entry: QueueEntry, change: (VideoDetails) -> VideoDetails) {
        val current = queue.find(entry.id)!!
        queueService.editDetails(CallerContext.LOCAL_DESKTOP, EditDetails(entry.id, current.version, change(current.details))).orFail()
    }

    private fun queued(details: VideoDetails): QueueEntry {
        fs.file("/videos/a.mp4")
        return queue.add(QueueEntry(TestAccounts.A.id, null, "/videos/a.mp4", details = details))
    }

    private fun uploadVideoAndDetails() {
        routine.start()
        uploads.finish(StepOutcome.Succeeded("vid-1"))
        uploads.finish(StepOutcome.Succeeded())
    }

    @Test
    fun theDirectRouteAddsThePlaylistItself() {
        queued(VideoDetails(playlistId = "PL1"))
        uploadVideoAndDetails()
        uploads.finish(StepOutcome.Succeeded())

        assertEquals(listOf("VIDEO", "DETAILS", "PLAYLIST"), uploads.requests.map { it.step.name })
        assertEquals(emptyList(), tasks.calls)
    }

    @Test
    fun theServiceRouteHandsThePlaylistToTheServiceInsteadOfAddingIt() {
        queued(VideoDetails(playlistId = "PL1", playlistViaService = true))

        uploadVideoAndDetails()

        assertEquals(listOf("VIDEO", "DETAILS"), uploads.requests.map { it.step.name })
        assertEquals(listOf("channelOf account-a", "create vid-1 PL1 null"), tasks.calls)
    }

    private val viaService = VideoDetails(playlistId = "PL1", playlistViaService = true)

    @Test
    fun theTaskIsForTheUploadedVideoAndItsIdIsKept() {
        val entry = queued(viaService)

        uploadVideoAndDetails()

        val task = tasks.tasks.values.single()
        assertEquals(listOf("vid-1", "PL1"), listOf(task.videoId, task.playlistId))
        assertEquals(tasks.tasks.keys.single(), queue.find(entry.id)!!.playlistServiceTaskId)
        assertEquals(JobState.SUCCESSFUL, queue.find(entry.id)!!.state)
    }

    @Test
    fun aScheduledVideosTaskIsDueAtItsPublishTime() {
        queued(viaService.copy(publishAt = Instant.parse("2026-12-30T17:00:00Z")))

        uploadVideoAndDetails()

        assertEquals(Instant.parse("2026-12-30T17:00:00Z"), tasks.tasks.values.single().dueAt)
    }

    @Test
    fun theServicesChannelIsTheOneOfTheEntrysAccount() {
        val other = tasks.link(TestAccounts.B.id.value)
        fs.file("/videos/b.mp4")
        queue.add(QueueEntry(TestAccounts.B.id, null, "/videos/b.mp4", details = viaService))

        uploadVideoAndDetails()

        assertEquals(other, tasks.tasks.values.single().channel)
    }

    @Test
    fun withoutAServiceOrALinkedChannelTheEntryFailsAtOnceWithItsError() {
        val notSetUp = queued(viaService)
        tasks.setUp = false
        uploadVideoAndDetails()
        val unlinked = FakePlaylistTaskPort()

        assertEquals(JobState.ERROR to JobError.PLAYLIST_SERVICE_NOT_SET_UP, queue.find(notSetUp.id)!!.let { it.state to it.error })
        assertEquals(PlaylistTaskResult.Done(null), unlinked.channelOf(TestAccounts.A.id.value))
    }

    @Test
    fun aChannelThatIsNotLinkedFailsTheEntryWithItsError() {
        val routineWithoutChannel = UploadRoutine(
            queue, uploads, fs, scheduler, clock, FixedRandom(17), events,
            ArchiveService(queue, archive, events, clock, FakeTransactions(), testVideoQueuing(queue, events)), testPostUploadActions(fs, events),
            testNotifications(), UploadRetry(), FakePlaylistTaskPort(),
        )
        val entry = queued(viaService)
        routineWithoutChannel.start()
        uploads.finish(StepOutcome.Succeeded("vid-1"))
        uploads.finish(StepOutcome.Succeeded())

        assertEquals(JobState.ERROR to JobError.PLAYLIST_SERVICE_CHANNEL_MISSING, queue.find(entry.id)!!.let { it.state to it.error })
    }

    @Test
    fun anUnreachableServiceIsAFailedAttemptAndRetriedLikeEveryStep() {
        val entry = queued(viaService)
        tasks.failNext = PlaylistTaskResult.TemporaryFailure("refused")
        uploadVideoAndDetails()
        val waiting = queue.find(entry.id)!!.state

        scheduler.advance(java.time.Duration.ofMinutes(5))

        assertEquals(1, tasks.tasks.size, "after the retry: ${queue.find(entry.id)}, first $waiting")
        assertEquals(JobState.SUCCESSFUL, queue.find(entry.id)!!.state)
    }

    @Test
    fun theLastFailedAttemptGivesUploadFailed() {
        val entry = queued(viaService)
        val failing = object : ink.stroh.stfuok.core.port.outbound.PlaylistTaskPort by tasks {
            override fun channelOf(youTubeChannelId: String) = PlaylistTaskResult.TemporaryFailure("down")
        }
        val routineFailing = UploadRoutine(
            queue, uploads, fs, scheduler, clock, FixedRandom(17), events,
            ArchiveService(queue, archive, events, clock, FakeTransactions(), testVideoQueuing(queue, events)), testPostUploadActions(fs, events),
            testNotifications(), UploadRetry(maxAttempts = 2), failing,
        )
        routineFailing.start()
        uploads.finish(StepOutcome.Succeeded("vid-1"))
        uploads.finish(StepOutcome.Succeeded())
        scheduler.advance(java.time.Duration.ofMinutes(10))

        assertEquals(JobState.ERROR to JobError.UPLOAD_FAILED, queue.find(entry.id)!!.let { it.state to it.error })
    }

    @Test
    fun aDoneStepIsNotRunAgainAfterARestart() {
        val entry = queued(viaService)
        uploadVideoAndDetails()
        val calls = tasks.calls.size

        routine.stop()
        routine.start()

        assertEquals(calls, tasks.calls.size)
        assertEquals(JobState.SUCCESSFUL, queue.find(entry.id)!!.state)
    }

    @Test
    fun anotherPlaylistUpdatesTheOpenTask() {
        val entry = queued(viaService)
        uploadVideoAndDetails()
        val task = queue.find(entry.id)!!.playlistServiceTaskId!!

        edit(entry) { it.copy(playlistId = "PL2") }

        assertEquals("PL2", tasks.tasks.getValue(task).playlistId)
        assertEquals(task, queue.find(entry.id)!!.playlistServiceTaskId)
        assertEquals(JobState.SUCCESSFUL, queue.find(entry.id)!!.state)
        assertEquals(1, tasks.tasks.size)
    }

    private fun uploadedTask(details: VideoDetails = viaService): Pair<QueueEntry, Long> {
        val entry = queued(details)
        uploadVideoAndDetails()
        return entry to queue.find(entry.id)!!.playlistServiceTaskId!!
    }

    @Test
    fun anotherPublicationTimeMovesTheOpenTask() {
        val (entry, task) = uploadedTask()

        edit(entry) { it.copy(publishAt = Instant.parse("2027-01-02T17:00:00Z")) }
        uploads.finish(StepOutcome.Succeeded()) // the details step sends the new time to YouTube first

        assertEquals(Instant.parse("2027-01-02T17:00:00Z"), tasks.tasks.getValue(task).dueAt)
    }

    @Test
    fun aDoneTaskGetsANewOneForAnotherPlaylistAndNothingForAnotherTime() {
        val (entry, task) = uploadedTask()
        tasks.finish(task)
        edit(entry) { it.copy(publishAt = Instant.parse("2027-01-02T17:00:00Z")) }
        uploads.finish(StepOutcome.Succeeded())
        val afterTime = tasks.tasks.keys.toList()

        edit(entry) { it.copy(playlistId = "PL2") }

        assertEquals(listOf(task), afterTime)
        val newTask = queue.find(entry.id)!!.playlistServiceTaskId!!
        assertEquals(listOf(task, newTask), tasks.tasks.keys.toList())
        assertEquals("PL2", tasks.tasks.getValue(newTask).playlistId)
    }

    @Test
    fun theDirectRouteDeletesTheOpenTaskAndAddsThePlaylistItself() {
        val (entry, task) = uploadedTask()

        edit(entry) { it.copy(playlistViaService = false) }
        uploads.finish(StepOutcome.Succeeded())

        assertEquals(false, task in tasks.tasks)
        assertEquals(null, queue.find(entry.id)!!.playlistServiceTaskId)
        assertEquals("PLAYLIST", uploads.requests.last().step.name)
    }

    @Test
    fun noPlaylistDeletesTheOpenTask() {
        val (entry, task) = uploadedTask()

        edit(entry) { it.copy(playlistId = null) }

        assertEquals(false, task in tasks.tasks)
        assertEquals(null, queue.find(entry.id)!!.playlistServiceTaskId)
    }
}
