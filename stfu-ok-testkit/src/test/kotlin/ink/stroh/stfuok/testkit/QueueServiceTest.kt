package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.PermissionEnforcement
import ink.stroh.stfuok.core.application.QueueService
import ink.stroh.stfuok.core.domain.DetailField
import ink.stroh.stfuok.core.domain.JobError
import ink.stroh.stfuok.core.domain.JobNotice
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.NotificationEvent
import ink.stroh.stfuok.core.domain.NotificationSettings
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.QueueCommand
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.domain.QueueFilter
import ink.stroh.stfuok.core.domain.ResumeData
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.UploadStep
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.ClearQueue
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.CallerKind
import ink.stroh.stfuok.core.port.inbound.EditDetails
import ink.stroh.stfuok.core.port.inbound.Enqueue
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.ExecuteQueueCommand
import ink.stroh.stfuok.core.port.inbound.MoveDirection
import ink.stroh.stfuok.core.port.inbound.MoveQueueEntry
import ink.stroh.stfuok.core.port.inbound.Permission
import ink.stroh.stfuok.core.port.inbound.QueueEntryView
import ink.stroh.stfuok.core.port.inbound.QueuePort
import ink.stroh.stfuok.core.port.inbound.QueueQuery
import ink.stroh.stfuok.core.port.inbound.RemoveQueueEntry
import ink.stroh.stfuok.core.port.inbound.ResultCategory
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse



class QueueServiceTest {

    private val caller = CallerContext.LOCAL_DESKTOP
    private val events = EventBus(MutableClock())
    private val templateOfA = Template(TemplateId(1), TestAccounts.A.id)
    private val templateOfB = Template(TemplateId(2), TestAccounts.B.id)
    private val repository = InMemoryQueueRepository()
    private val png = byteArrayOf(1, 2, 3)
    private val previews = FakeThumbnailPreview(mapOf("/t/a.png" to png))
    private val service = QueueService(repository, InMemoryTemplateRepository(templateOfA, templateOfB), events, testVideoQueuing(repository, events), previews)

    @Test
    fun anEnqueuedVideoBelongsToTheAccountOfItsTemplate() {
        val added = service.enqueue(caller, Enqueue("/videos/clip.mp4", templateOfB.id)).orFail()

        assertEquals(TestAccounts.B.id, added.accountId)
        assertEquals(listOf(added), service.list(caller, QueueQuery()).orFail().items)
    }

    @Test
    fun aVideoForAnUnknownTemplateIsNotEnqueued() {
        val result = service.enqueue(caller, Enqueue("/videos/clip.mp4", TemplateId(9)))

        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.TEMPLATE_NOT_FOUND, listOf("9"))), result)
        assertEquals(0, service.list(caller, QueueQuery()).orFail().total)
    }

    @Test
    fun enqueueingAQueuedVideoAgainReturnsTheQueuedEntry() {
        val first = service.enqueue(caller, Enqueue("/videos/clip.mp4", templateOfA.id)).orFail()

        val again = service.enqueue(caller, Enqueue("/videos/clip.mp4", templateOfA.id)).orFail()

        assertEquals(first, again)
        assertEquals(1, service.list(caller, QueueQuery()).orFail().total)
    }

    @Test
    fun aPageOutsideTheLimitsIsRejected() {
        for (page in listOf(PageRequest(-1, 10), PageRequest(0, 0), PageRequest(0, 501))) {
            val result = service.list(caller, QueueQuery(page = page))

            assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.INVALID_PAGE, listOf("${page.offset}", "${page.limit}"))), result)
        }
        service.list(caller, QueueQuery(page = PageRequest(0, 500))).orFail()
    }

    /** DEC N4: the view shows the queue position. */
    @Test
    fun theViewShowsTheQueuePosition() {
        val first = service.enqueue(caller, Enqueue("/videos/1.mp4", templateOfA.id)).orFail()
        val second = service.enqueue(caller, Enqueue("/videos/2.mp4", templateOfB.id)).orFail()

        assertEquals(listOf(repository.find(first.id)?.position, repository.find(second.id)?.position), listOf(first.position, second.position))
        assertEquals(listOf(1L, 2L), service.list(caller, QueueQuery()).orFail().items.map { it.position })
    }

    /** DEC N3: an entry moved up changes places with the one before it; both are stored as their next version. */
    @Test
    fun anEntryMovedUpChangesPlacesWithTheOneBeforeIt() {
        val first = service.enqueue(caller, Enqueue("/videos/1.mp4", templateOfA.id)).orFail()
        val second = service.enqueue(caller, Enqueue("/videos/2.mp4", templateOfB.id)).orFail()
        service.enqueue(caller, Enqueue("/videos/3.mp4", templateOfA.id)).orFail()

        val moved = service.move(caller, MoveQueueEntry(second.id, second.version, MoveDirection.UP)).orFail()

        assertEquals(second.copy(version = second.version + 1, position = first.position), moved)
        assertEquals(listOf("/videos/2.mp4", "/videos/1.mp4", "/videos/3.mp4"), service.list(caller, QueueQuery()).orFail().items.map { it.videoFile })
        assertEquals(first.version + 1, repository.find(first.id)?.version)
    }

    /** DEC N3: an entry moved down changes places with the one after it. */
    @Test
    fun anEntryMovedDownChangesPlacesWithTheOneAfterIt() {
        service.enqueue(caller, Enqueue("/videos/1.mp4", templateOfA.id)).orFail()
        val second = service.enqueue(caller, Enqueue("/videos/2.mp4", templateOfB.id)).orFail()
        val third = service.enqueue(caller, Enqueue("/videos/3.mp4", templateOfA.id)).orFail()

        val moved = service.move(caller, MoveQueueEntry(second.id, second.version, MoveDirection.DOWN)).orFail()

        assertEquals(second.copy(version = second.version + 1, position = third.position), moved)
        assertEquals(listOf("/videos/1.mp4", "/videos/3.mp4", "/videos/2.mp4"), service.list(caller, QueueQuery()).orFail().items.map { it.videoFile })
    }

    /** DEC N6: the first entry cannot move up, the last not down; nothing changes. */
    @Test
    fun theFirstEntryCannotMoveUpAndTheLastNotDown() {
        val first = service.enqueue(caller, Enqueue("/videos/1.mp4", templateOfA.id)).orFail()
        val last = service.enqueue(caller, Enqueue("/videos/2.mp4", templateOfB.id)).orFail()

        val up = service.move(caller, MoveQueueEntry(first.id, first.version, MoveDirection.UP))
        val down = service.move(caller, MoveQueueEntry(last.id, last.version, MoveDirection.DOWN))

        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.QUEUE_ENTRY_AT_START, emptyList())), up)
        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.QUEUE_ENTRY_AT_END, emptyList())), down)
        assertEquals(ResultCategory.INVALID_INPUT, up.category)
        assertEquals(listOf(first, last), service.list(caller, QueueQuery()).orFail().items)
    }

    /** DEC N3: a move based on an outdated version changes nothing; an unknown entry is not found. */
    @Test
    fun aMoveBasedOnAnOutdatedVersionOrForAnUnknownEntryChangesNothing() {
        val first = service.enqueue(caller, Enqueue("/videos/1.mp4", templateOfA.id)).orFail()
        val second = service.enqueue(caller, Enqueue("/videos/2.mp4", templateOfA.id)).orFail()
        val current = service.execute(caller, ExecuteQueueCommand(second.id, second.version, QueueCommand.SKIP)).orFail()

        val outdated = service.move(caller, MoveQueueEntry(second.id, second.version, MoveDirection.UP))
        val unknown = service.move(caller, MoveQueueEntry(QueueEntryId(99), 1, MoveDirection.UP))

        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.VERSION_CONFLICT, listOf("${second.version}", "${current.version}"))), outdated)
        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.QUEUE_ENTRY_NOT_FOUND, listOf("99"))), unknown)
        assertEquals(listOf(first, current), service.list(caller, QueueQuery()).orFail().items)
    }

    @Test
    fun aCommandChangesTheEntryAsItsNextVersion() {
        val entry = service.enqueue(caller, Enqueue("/videos/clip.mp4", templateOfA.id)).orFail()

        val skipped = service.execute(caller, ExecuteQueueCommand(entry.id, entry.version, QueueCommand.SKIP)).orFail()

        assertEquals(entry.copy(skipped = true, version = entry.version + 1), skipped)
        assertEquals(listOf(skipped), service.list(caller, QueueQuery()).orFail().items)
    }

    @Test
    fun aCommandThatIsNotAllowedInTheStateOfTheEntryChangesNothing() {
        val entry = service.enqueue(caller, Enqueue("/videos/clip.mp4", templateOfA.id)).orFail()

        val result = service.execute(caller, ExecuteQueueCommand(entry.id, entry.version, QueueCommand.PAUSE))

        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.COMMAND_NOT_ALLOWED, listOf("PAUSE", "NOT_STARTED"))), result)
        assertEquals(listOf(entry), service.list(caller, QueueQuery()).orFail().items)
    }

    @Test
    fun aCommandBasedOnAnOutdatedVersionChangesNothing() {
        val entry = service.enqueue(caller, Enqueue("/videos/clip.mp4", templateOfA.id)).orFail()
        val current = service.execute(caller, ExecuteQueueCommand(entry.id, entry.version, QueueCommand.SKIP)).orFail()

        val result = service.execute(caller, ExecuteQueueCommand(entry.id, entry.version, QueueCommand.CANCEL))

        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.VERSION_CONFLICT, listOf("${entry.version}", "${current.version}"))), result)
        assertEquals(listOf(current), service.list(caller, QueueQuery()).orFail().items)
    }

    /** Another writer changes the entry between reading and storing it. */
    @Test
    fun aCommandLosingARaceAgainstAnotherChangeIsAConflict() {
        val racingRepository = object : QueueRepository by repository {
            override fun find(id: QueueEntryId) = repository.find(id)?.also { repository.update(it.copy(skipped = true)) }
        }
        val racingService = QueueService(racingRepository, InMemoryTemplateRepository(templateOfA), events, testVideoQueuing(racingRepository, events), FakeThumbnailPreview())
        val entry = racingService.enqueue(caller, Enqueue("/videos/clip.mp4", templateOfA.id)).orFail()

        val result = racingService.execute(caller, ExecuteQueueCommand(entry.id, entry.version, QueueCommand.CANCEL))

        assertEquals(ResultCategory.CONFLICT, result.category)
        assertEquals(JobState.NOT_STARTED, repository.find(entry.id)?.state)
    }

    /** The neighbour is changed by another writer between reading and swapping (DEC N2, N3). */
    @Test
    fun aMoveLosingARaceAgainstAnotherChangeIsAConflict() {
        val racingRepository = object : QueueRepository by repository {
            override fun neighbour(id: QueueEntryId, up: Boolean) = repository.neighbour(id, up)?.also { repository.update(it.copy(skipped = true)) }
        }
        val racingService = QueueService(racingRepository, InMemoryTemplateRepository(templateOfA), events, testVideoQueuing(racingRepository, events), FakeThumbnailPreview())
        racingService.enqueue(caller, Enqueue("/videos/1.mp4", templateOfA.id)).orFail()
        val second = racingService.enqueue(caller, Enqueue("/videos/2.mp4", templateOfA.id)).orFail()

        val result = racingService.move(caller, MoveQueueEntry(second.id, second.version, MoveDirection.UP))

        assertEquals(ResultCategory.CONFLICT, result.category)
        assertEquals(listOf("/videos/1.mp4", "/videos/2.mp4"), repository.query(QueueFilter(), PageRequest(0, 10)).items.map { it.videoFile })
    }

    @Test
    fun aCommandForAnUnknownEntryIsNotFound() {
        val result = service.execute(caller, ExecuteQueueCommand(QueueEntryId(99), 1, QueueCommand.SKIP))

        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.QUEUE_ENTRY_NOT_FOUND, listOf("99"))), result)
    }

    @Test
    fun aRemovedEntryLeavesTheQueue() {
        val removed = service.enqueue(caller, Enqueue("/videos/1.mp4", templateOfA.id)).orFail()
        val kept = service.enqueue(caller, Enqueue("/videos/2.mp4", templateOfA.id)).orFail()

        service.remove(caller, RemoveQueueEntry(removed.id, removed.version)).orFail()

        assertEquals(listOf(kept), service.list(caller, QueueQuery()).orFail().items)
    }

    /** DEC Q216, W2: "x" removes every entry of the account, in queue order, one event each; other accounts keep theirs. */
    @Test
    fun clearingRemovesEveryEntryOfTheAccount() {
        val first = service.enqueue(caller, Enqueue("/videos/1.mp4", templateOfA.id)).orFail()
        val other = service.enqueue(caller, Enqueue("/videos/b.mp4", templateOfB.id)).orFail()
        val second = service.enqueue(caller, Enqueue("/videos/2.mp4", templateOfA.id)).orFail()
        val removed = mutableListOf<String>()
        events.subscribe(caller) { if (it.type == EventType.QUEUE_ENTRY_REMOVED) removed += it.entityId }

        service.clear(caller, ClearQueue(TestAccounts.A.id)).orFail()

        assertEquals(listOf(other), service.list(caller, QueueQuery()).orFail().items)
        assertEquals(listOf("queueEntry:${first.id.value}", "queueEntry:${second.id.value}"), removed)
    }

    @Test
    fun removingWithAnOutdatedVersionKeepsTheEntry() {
        val entry = service.enqueue(caller, Enqueue("/videos/clip.mp4", templateOfA.id)).orFail()
        val current = service.execute(caller, ExecuteQueueCommand(entry.id, entry.version, QueueCommand.SKIP)).orFail()

        val result = service.remove(caller, RemoveQueueEntry(entry.id, entry.version))

        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.VERSION_CONFLICT, listOf("${entry.version}", "${current.version}"))), result)
        assertEquals(listOf(current), service.list(caller, QueueQuery()).orFail().items)
    }

    @Test
    fun removingAnUnknownEntryIsNotFound() {
        val result = service.remove(caller, RemoveQueueEntry(QueueEntryId(99), 1))

        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.QUEUE_ENTRY_NOT_FOUND, listOf("99"))), result)
    }

    @Test
    fun enqueueingAnnouncesTheNewEntryOnce() {
        val received = subscribe()

        val added = service.enqueue(caller, Enqueue("/videos/clip.mp4", templateOfB.id)).orFail()
        service.enqueue(caller, Enqueue("/videos/clip.mp4", templateOfB.id)).orFail()

        assertEquals(
            listOf("QUEUE_ENTRY_ADDED queueEntry:${added.id.value} ${TestAccounts.B.id.value} {videoFile=/videos/clip.mp4, state=NOT_STARTED, skipped=false, version=1}"),
            received.map { "${it.type} ${it.entityId} ${it.accountId?.value} ${it.data}" },
        )
    }

    @Test
    fun aCommandAnnouncesTheChangedEntry() {
        val entry = service.enqueue(caller, Enqueue("/videos/clip.mp4", templateOfB.id)).orFail()
        val received = subscribe()

        service.execute(caller, ExecuteQueueCommand(entry.id, entry.version, QueueCommand.CANCEL)).orFail()
        service.execute(caller, ExecuteQueueCommand(entry.id, entry.version, QueueCommand.SKIP))

        assertEquals(
            listOf("QUEUE_ENTRY_CHANGED queueEntry:${entry.id.value} ${TestAccounts.B.id.value} {videoFile=/videos/clip.mp4, state=CANCELED, skipped=false, version=2}"),
            received.map { "${it.type} ${it.entityId} ${it.accountId?.value} ${it.data}" },
        )
    }

    /** DEC N4: both entries that changed places are announced, the moved one first. */
    @Test
    fun movingAnnouncesBothEntriesThatChangedPlaces() {
        val first = service.enqueue(caller, Enqueue("/videos/1.mp4", templateOfA.id)).orFail()
        val second = service.enqueue(caller, Enqueue("/videos/2.mp4", templateOfB.id)).orFail()
        val received = subscribe()

        service.move(caller, MoveQueueEntry(second.id, second.version, MoveDirection.UP)).orFail()

        assertEquals(
            listOf(
                "QUEUE_ENTRY_CHANGED queueEntry:${second.id.value} ${TestAccounts.B.id.value} {videoFile=/videos/2.mp4, state=NOT_STARTED, skipped=false, version=2}",
                "QUEUE_ENTRY_CHANGED queueEntry:${first.id.value} ${TestAccounts.A.id.value} {videoFile=/videos/1.mp4, state=NOT_STARTED, skipped=false, version=2}",
            ),
            received.map { "${it.type} ${it.entityId} ${it.accountId?.value} ${it.data}" },
        )
    }

    @Test
    fun removingAnnouncesTheRemovedEntry() {
        val entry = service.enqueue(caller, Enqueue("/videos/clip.mp4", templateOfB.id)).orFail()
        val received = subscribe()

        service.remove(caller, RemoveQueueEntry(entry.id, entry.version)).orFail()

        assertEquals(
            listOf("QUEUE_ENTRY_REMOVED queueEntry:${entry.id.value} ${TestAccounts.B.id.value} {videoFile=/videos/clip.mp4, state=NOT_STARTED, skipped=false, version=1}"),
            received.map { "${it.type} ${it.entityId} ${it.accountId?.value} ${it.data}" },
        )
    }

    @Test
    fun theUploadRoutineIsOfferedTheReadyEntriesInQueueOrder() {
        val first = service.enqueue(caller, Enqueue("/videos/1.mp4", templateOfA.id)).orFail()
        val skipped = service.enqueue(caller, Enqueue("/videos/2.mp4", templateOfA.id)).orFail()
        service.execute(caller, ExecuteQueueCommand(skipped.id, skipped.version, QueueCommand.SKIP)).orFail()
        val canceled = service.enqueue(caller, Enqueue("/videos/3.mp4", templateOfB.id)).orFail()
        service.execute(caller, ExecuteQueueCommand(canceled.id, canceled.version, QueueCommand.CANCEL)).orFail()
        val last = service.enqueue(caller, Enqueue("/videos/4.mp4", templateOfB.id)).orFail()

        assertEquals(listOf(first.id, last.id), service.uploadCandidates().map { it.id })
    }

    /** spec/05: the resume handle is never returned by a port meant for other adapters. */
    @Test
    fun theViewOfAnEntryLeavesOutTheResumeHandle() {
        val entry = service.enqueue(caller, Enqueue("/videos/clip.mp4", templateOfA.id)).orFail()
        val stored = repository.find(entry.id)!!
        repository.update(stored.copy(resumeData = ResumeData("handle-123", 10, 100, Instant.EPOCH, Instant.EPOCH)))

        val listed = service.list(caller, QueueQuery()).orFail().items.single()

        assertFalse("handle-123" in listed.toString())
        assertFalse(QueueEntryView::class.java.declaredFields.any { "resume" in it.name.lowercase() || "handle" in it.name.lowercase() })
    }

    @Test
    fun theQueueCanBeListedForOneAccountInPages() {
        (1..3).forEach { service.enqueue(caller, Enqueue("/videos/a$it.mp4", templateOfA.id)).orFail() }
        service.enqueue(caller, Enqueue("/videos/b.mp4", templateOfB.id)).orFail()

        val page = service.list(caller, QueueQuery(QueueFilter(accountId = TestAccounts.A.id), PageRequest(1, 1))).orFail()

        assertEquals(listOf("/videos/a2.mp4"), page.items.map { it.videoFile })
        assertEquals(3, page.total)
    }

    @Test
    fun aReaderMayListTheQueueButNotChangeIt() {
        val port = PermissionEnforcement.protect(QueuePort::class.java, service)
        val reader = CallerContext(CallerKind.WEB_CLIENT, setOf(Permission.READ))
        val entry = service.enqueue(caller, Enqueue("/videos/clip.mp4", templateOfA.id)).orFail()
        val denied = UseCaseResult.Failure(UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("CONTROL_QUEUE")))

        assertEquals(1, port.list(reader, QueueQuery()).orFail().total)
        assertEquals(denied, port.enqueue(reader, Enqueue("/videos/other.mp4", templateOfA.id)))
        assertEquals(denied, port.execute(reader, ExecuteQueueCommand(entry.id, entry.version, QueueCommand.SKIP)))
        assertEquals(denied, port.remove(reader, RemoveQueueEntry(entry.id, entry.version)))
        assertEquals(denied, port.editDetails(reader, EditDetails(entry.id, entry.version, VideoDetails(title = "New"))))
        assertEquals(denied, port.move(reader, MoveQueueEntry(entry.id, entry.version, MoveDirection.DOWN)))
        assertEquals(denied, port.clear(reader, ClearQueue(TestAccounts.A.id)))
    }

    /** DEC W2: the view tells whether the video is on YouTube already (then the insert-only options are gone). */
    @Test
    fun theViewTellsWhetherTheVideoIsUploaded() {
        val waiting = service.enqueue(caller, Enqueue("/videos/1.mp4", templateOfA.id)).orFail()
        val stored = repository.find(waiting.id)!!
        repository.update(stored.copy(videoId = "vid-1"))

        assertEquals(listOf(false, true), listOf(waiting.videoUploaded, service.entry(caller, waiting.id).orFail().videoUploaded))
    }

    /** DEC W2: an empty queue is cleared without a word. */
    @Test
    fun anEmptyQueueIsClearedWithoutComplaint() {
        assertEquals(UseCaseResult.Success(Unit), service.clear(caller, ClearQueue(TestAccounts.A.id)))
    }

    /** analysis/04 1.7, DEC Q33b: a changed title re-runs the finished details step, nothing else. */
    @Test
    fun editingTheDetailsStoresThemAndReopensOnlyTheAffectedFinishedSteps() {
        val entry = repository.add(
            QueueEntry(TestAccounts.A.id, templateOfA.id, "/videos/clip.mp4", JobState.PAUSED)
                .copy(doneSteps = setOf(UploadStep.VIDEO, UploadStep.THUMBNAIL, UploadStep.DETAILS)),
        )
        val received = subscribe()

        val view = service.editDetails(caller, EditDetails(entry.id, entry.version, VideoDetails(title = "New"))).orFail()

        assertEquals(VideoDetails(title = "New"), view.details)
        assertEquals(setOf(UploadStep.VIDEO, UploadStep.THUMBNAIL), repository.find(entry.id)!!.doneSteps)
        assertEquals(listOf("QUEUE_ENTRY_CHANGED"), received.map { it.type.name })
    }

    /** SC17: an edit adds the fields it changed to those the details step has not sent yet. */
    @Test
    fun editingAddsTheChangedFieldsToThoseNotSentYet() {
        val entry = repository.add(
            QueueEntry(TestAccounts.A.id, templateOfA.id, "/videos/clip.mp4", JobState.PAUSED, details = VideoDetails(title = "Old"))
                .copy(changedDetails = setOf(DetailField.TITLE)),
        )

        service.editDetails(caller, EditDetails(entry.id, entry.version, VideoDetails(title = "Old", description = "New"))).orFail()

        assertEquals(setOf(DetailField.TITLE, DetailField.DESCRIPTION), repository.find(entry.id)!!.changedDetails)
    }

    /**
     * DEC Q254: editing a successful upload reopens only the affected steps and lets it wait again; the video step stays
     * done. Saving without a change leaves it successful.
     */
    @Test
    fun editingASuccessfulUploadLetsItWaitForTheChangedSteps() {
        val done = setOf(UploadStep.VIDEO, UploadStep.THUMBNAIL, UploadStep.DETAILS, UploadStep.PLAYLIST)
        val entry = repository.add(
            QueueEntry(TestAccounts.A.id, templateOfA.id, "/videos/clip.mp4", JobState.SUCCESSFUL, details = VideoDetails(title = "Old"))
                .copy(videoId = "vid-1", doneSteps = done),
        )
        val unchanged = service.editDetails(caller, EditDetails(entry.id, entry.version, VideoDetails(title = "Old"))).orFail()

        service.editDetails(caller, EditDetails(entry.id, unchanged.version, VideoDetails(title = "Old", playlistId = "PL2"))).orFail()

        assertEquals(JobState.SUCCESSFUL, unchanged.state)
        assertEquals(JobState.NOT_STARTED to (done - UploadStep.PLAYLIST), repository.find(entry.id)!!.let { it.state to it.doneSteps })
    }

    /** spec/05, DEC Q34f: the UI shows why an upload started over. */
    @Test
    fun theViewShowsWhyTheUploadStartedOver() {
        repository.add(QueueEntry(TestAccounts.A.id, templateOfA.id, "/videos/clip.mp4", notice = JobNotice.RESTARTED_FILE_CHANGED))

        val view = service.list(caller, QueueQuery()).orFail().items.single()

        assertEquals(JobNotice.RESTARTED_FILE_CHANGED, view.notice)
    }

    /** DEC Q33c: a video queued through the port carries the details of its template. */
    @Test
    fun anEnqueuedVideoCarriesTheDetailsOfItsTemplate() {
        val titled = templateOfA.copy(title = "Folge 1")
        val titledService = QueueService(repository, InMemoryTemplateRepository(titled), events, testVideoQueuing(repository, events), previews)

        val added = titledService.enqueue(caller, Enqueue("/videos/clip.mp4", titled.id)).orFail()

        assertEquals("Folge 1", added.details.title)
    }

    private fun subscribe(): List<Event> {
        val received = mutableListOf<Event>()
        events.subscribe(caller) { received += it }
        return received
    }


    /** DEC Q60, analysis/02 W5: the notification settings are edited with the details, under one version check. */
    @Test
    fun editingTheDetailsCanChangeTheNotificationSettingsToo() {
        val entry = repository.add(QueueEntry(TestAccounts.A.id, templateOfA.id, "/videos/clip.mp4"))
        val settings = NotificationSettings(mail = setOf(NotificationEvent.UPLOAD_FINISHED), mailReceiver = "me@example.org")

        val view = service.editDetails(caller, EditDetails(entry.id, entry.version, VideoDetails(title = "New"), settings)).orFail()

        assertEquals(settings, repository.find(entry.id)!!.notifications)
        assertEquals(settings, view.notifications)
    }


    /** DEC Q60, spec/09 rule 4: an outdated version changes neither the details nor the settings; without settings they stay. */
    @Test
    fun theNotificationSettingsShareTheVersionCheckAndStayWhenLeftOut() {
        val entry = repository.add(QueueEntry(TestAccounts.A.id, templateOfA.id, "/videos/clip.mp4"))
        val settings = NotificationSettings(mailReceiver = "me@example.org")

        val stale = service.editDetails(caller, EditDetails(entry.id, entry.version + 1, VideoDetails(title = "New"), settings))
        service.editDetails(caller, EditDetails(entry.id, entry.version, VideoDetails(title = "Kept settings"))).orFail()

        assertEquals(ErrorCode.VERSION_CONFLICT, (stale as UseCaseResult.Failure).error.code)
        assertEquals("Kept settings" to NotificationSettings(), repository.find(entry.id)!!.let { it.details.title to it.notifications })
    }

    /** DEC Q140: the UI enables its menu from these, without own rules. */
    @Test
    fun anEntryTellsWhichCommandsItAcceptsNow() {
        val waiting = repository.add(QueueEntry(TestAccounts.A.id, templateOfA.id, "/v/a.mp4"))
        val paused = repository.add(QueueEntry(TestAccounts.A.id, templateOfA.id, "/v/b.mp4", state = JobState.PAUSED))
        val done = repository.add(QueueEntry(TestAccounts.A.id, templateOfA.id, "/v/c.mp4", state = JobState.SUCCESSFUL))

        val commands = service.list(caller, QueueQuery()).orFail().items.associate { it.id to it.commands }

        assertEquals(setOf(QueueCommand.CANCEL, QueueCommand.SKIP, QueueCommand.UNSKIP, QueueCommand.RESET), commands[waiting.id])
        assertEquals(setOf(QueueCommand.CONTINUE, QueueCommand.CANCEL, QueueCommand.SKIP, QueueCommand.UNSKIP, QueueCommand.RESET), commands[paused.id])
        assertEquals(emptySet(), commands[done.id])
    }

    /** DEC M1: the UI shows why the job needs attention. */
    @Test
    fun anEntryInErrorTellsItsError() {
        repository.add(QueueEntry(TestAccounts.A.id, templateOfA.id, "/v/a.mp4", state = JobState.ERROR, error = JobError.VIDEO_FILE_MISSING))

        assertEquals(JobError.VIDEO_FILE_MISSING, service.list(caller, QueueQuery()).orFail().items.single().error)
    }

    /** DEC M1: after a change event the UI reads just that entry. */
    @Test
    fun oneEntryCanBeRead() {
        val added = service.enqueue(caller, Enqueue("/videos/clip.mp4", templateOfA.id)).orFail()

        assertEquals(added, service.entry(caller, added.id).orFail())
        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.QUEUE_ENTRY_NOT_FOUND, listOf("99"))), service.entry(caller, QueueEntryId(99)))
    }

    /** DEC Q139: the preview of the entry's thumbnail, by entry id, so no client can read a file it names. */
    @Test
    fun theThumbnailOfAnEntryComesAsAPreview() {
        val entry = repository.add(QueueEntry(TestAccounts.A.id, templateOfA.id, "/v/a.mp4", details = VideoDetails(thumbnail = "/t/a.png")))

        val preview = service.thumbnail(caller, entry.id, 128, 72).orFail()

        assertEquals(png.toList(), preview?.toList())
        assertEquals(listOf(FakeThumbnailPreview.Request("/t/a.png", 128, 72)), previews.requests)
    }

    @Test
    fun withoutAThumbnailOrAReadableImageThereIsNoPreview() {
        val none = repository.add(QueueEntry(TestAccounts.A.id, templateOfA.id, "/v/a.mp4"))
        val unreadable = repository.add(QueueEntry(TestAccounts.A.id, templateOfA.id, "/v/b.mp4", details = VideoDetails(thumbnail = "/t/broken.png")))

        assertEquals(null, service.thumbnail(caller, none.id, 128, 72).orFail())
        assertEquals(null, service.thumbnail(caller, unreadable.id, 128, 72).orFail())
        assertEquals(listOf("/t/broken.png"), previews.requests.map { it.file })
        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.QUEUE_ENTRY_NOT_FOUND, listOf("99"))), service.thumbnail(caller, QueueEntryId(99), 128, 72))
    }

    /** DEC Q143: the wait is shown only while the job waits; a paused job keeps no stale time. */
    @Test
    fun aWaitingEntryTellsWhenItRunsAgain() {
        val at = Instant.parse("2026-01-16T08:17:00Z")
        val broke = repository.add(QueueEntry(TestAccounts.A.id, templateOfA.id, "/v/a.mp4", state = JobState.BROKE, retryAt = at))
        val paused = repository.add(QueueEntry(TestAccounts.A.id, templateOfA.id, "/v/b.mp4", state = JobState.PAUSED, retryAt = at))

        assertEquals(at, service.entry(caller, broke.id).orFail().retryAt)
        assertEquals(null, service.entry(caller, paused.id).orFail().retryAt)
    }
}
