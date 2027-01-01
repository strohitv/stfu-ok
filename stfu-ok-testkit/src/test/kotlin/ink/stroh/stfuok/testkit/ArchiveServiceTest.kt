package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.ArchiveService
import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.PermissionEnforcement
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.ArchiveEntry
import ink.stroh.stfuok.core.domain.ArchiveEntryId
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.License
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.Privacy
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.domain.QueueFilter
import ink.stroh.stfuok.core.domain.ResumeData
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.port.inbound.AddToArchive
import ink.stroh.stfuok.core.port.inbound.ArchiveEntryView
import ink.stroh.stfuok.core.port.inbound.ArchivePort
import ink.stroh.stfuok.core.port.inbound.ArchiveQuery
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CallerKind
import ink.stroh.stfuok.core.port.inbound.DeleteArchiveEntry
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.MoveBackToQueue
import ink.stroh.stfuok.core.port.inbound.Permission
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull



class ArchiveServiceTest {

    private val caller = CallerContext.LOCAL_DESKTOP
    private val clock = MutableClock()
    private val events = EventBus(clock)
    private val queue = InMemoryQueueRepository()
    private val archive = InMemoryArchiveRepository()
    private val transactions = FakeTransactions()
    private val service = ArchiveService(queue, archive, events, clock, transactions, testVideoQueuing(queue, events))

    /**
     * SC7, DEC Q253: a successful upload is archived right when it finishes, not when the app closes, and stays in the
     * queue, so it can still be edited (replaces "moves from the queue").
     */
    @Test
    fun aSuccessfulEntryIsArchivedAndStaysInTheQueue() {
        val entry = queued("/videos/clip.mp4", JobState.SUCCESSFUL)

        val archived = service.archiveSuccessful(entry.id).orFail()

        assertEquals(ArchiveEntryView(archived.id, TestAccounts.B.id, "/videos/clip.mp4", TemplateId(2), clock.instant()), archived)
        assertEquals(entry, queue.find(entry.id))
        assertEquals(listOf(archived.id), archive.query(null, PageRequest(0, 10)).items.map { it.id })
    }

    /** The archive tab shows the uploaded video's title (DEC Q199); a blank title is stored as none. */
    @Test
    fun anArchivedEntryKeepsTheVideoTitle() {
        val titled = queue.update(queued("/videos/titled.mp4", JobState.SUCCESSFUL).let { it.copy(details = it.details.copy(title = "Mein Video")) })!!
        val blank = queue.update(queued("/videos/blank.mp4", JobState.SUCCESSFUL).let { it.copy(details = it.details.copy(title = "  ")) })!!

        val titles = listOf(titled, blank).map { service.archiveSuccessful(it.id).orFail().title }

        assertEquals(listOf("Mein Video", null), titles)
        assertEquals(listOf("Mein Video", null), service.list(caller, ArchiveQuery()).orFail().items.map { it.title })
    }

    /** The old app never archived failed, canceled or removed jobs (SC7). */
    @Test
    fun anEntryThatIsNotSuccessfulIsNotArchived() {
        for (state in JobState.entries - JobState.SUCCESSFUL) {
            val entry = queued("/videos/$state.mp4", state)

            val result = service.archiveSuccessful(entry.id)

            assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.COMMAND_NOT_ALLOWED, listOf("ARCHIVE", "$state"))), result)
            assertEquals(entry, queue.find(entry.id))
        }
        assertEquals(0, archive.query(null, PageRequest(0, 10)).total)
    }

    @Test
    fun archivingAnUnknownQueueEntryIsNotFound() {
        val result = service.archiveSuccessful(QueueEntryId(99))

        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.QUEUE_ENTRY_NOT_FOUND, listOf("99"))), result)
    }

    /** DEC Q253: the entry stays in the queue, so only the archive announces it. */
    @Test
    fun archivingAnnouncesTheEntryEnteringTheArchive() {
        val entry = queued("/videos/clip.mp4", JobState.SUCCESSFUL)
        val received = subscribe()

        val archived = service.archiveSuccessful(entry.id).orFail()

        assertEquals(
            listOf(
                "ARCHIVE_ENTRY_ADDED archiveEntry:${archived.id.value} account-b {videoFile=/videos/clip.mp4}",
            ),
            received.map { if (it.type == EventType.QUEUE_ENTRY_REMOVED) "${it.type} ${it.entityId} ${it.accountId?.value}" else "${it.type} ${it.entityId} ${it.accountId?.value} ${it.data}" },
        )
    }

    @Test
    fun theArchiveCanBeListedForOneAccountInPages() {
        val archived = (1..3).map { service.archiveSuccessful(queued("/videos/b$it.mp4", JobState.SUCCESSFUL).id).orFail() }
        service.archiveSuccessful(queued("/videos/a.mp4", JobState.SUCCESSFUL, TestAccounts.A.id).id).orFail()

        val page = service.list(caller, ArchiveQuery(TestAccounts.B.id, PageRequest(1, 1))).orFail()

        assertEquals(listOf(archived[1]), page.items)
        assertEquals(3, page.total)
    }

    @Test
    fun anArchivePageOutsideTheLimitsIsRejected() {
        for (page in listOf(PageRequest(-1, 10), PageRequest(0, 0), PageRequest(0, 501))) {
            val result = service.list(caller, ArchiveQuery(page = page))

            assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.INVALID_PAGE, listOf("${page.offset}", "${page.limit}"))), result)
        }
    }

    @Test
    fun aDeletedEntryLeavesTheArchive() {
        val deleted = service.archiveSuccessful(queued("/videos/1.mp4", JobState.SUCCESSFUL).id).orFail()
        val kept = service.archiveSuccessful(queued("/videos/2.mp4", JobState.SUCCESSFUL).id).orFail()

        service.delete(caller, DeleteArchiveEntry(deleted.id)).orFail()

        assertEquals(listOf(kept), service.list(caller, ArchiveQuery()).orFail().items)
    }

    @Test
    fun deletingAnUnknownArchiveEntryIsNotFound() {
        val result = service.delete(caller, DeleteArchiveEntry(ArchiveEntryId(99)))

        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.ARCHIVE_ENTRY_NOT_FOUND, listOf("99"))), result)
    }

    @Test
    fun deletingAnnouncesTheRemovedArchiveEntry() {
        val archived = service.archiveSuccessful(queued("/videos/clip.mp4", JobState.SUCCESSFUL).id).orFail()
        val received = subscribe()

        service.delete(caller, DeleteArchiveEntry(archived.id)).orFail()

        assertEquals(
            listOf("ARCHIVE_ENTRY_REMOVED archiveEntry:${archived.id.value} account-b {videoFile=/videos/clip.mp4}"),
            received.map { "${it.type} ${it.entityId} ${it.accountId?.value} ${it.data}" },
        )
    }

    /** DEC N1: an entry moved back goes to the end of the queue, even if it was first before. */
    @Test
    fun anEntryMovedBackGoesToTheEndOfTheQueue() {
        val archived = archivedAndRemovedFromTheQueue("/videos/clip.mp4")
        queue.add(QueueEntry(TestAccounts.A.id, TemplateId(1), "/videos/other.mp4"))

        service.moveBack(caller, MoveBackToQueue(archived.id)).orFail()

        assertEquals(listOf("/videos/other.mp4", "/videos/clip.mp4"), queue.query(QueueFilter(), PageRequest(0, 10)).items.map { it.videoFile })
    }

    /** DEC Q40, Q44: from the start, with its template kept as reference and without its cleanup script. */
    @Test
    fun anEntryMovedBackIsQueuedAgainFromTheStart() {
        queue.add(QueueEntry(TestAccounts.A.id, TemplateId(1), "/videos/other.mp4"))
        val archived = archivedAndRemovedFromTheQueue("/videos/clip.mp4")

        val requeued = service.moveBack(caller, MoveBackToQueue(archived.id)).orFail()

        val expected = QueueEntry(TestAccounts.B.id, TemplateId(2), "/videos/clip.mp4", id = requeued.id, version = 1, position = 2, runsCleanup = false)
        assertEquals(expected, queue.find(requeued.id))
        assertEquals(listOf("/videos/other.mp4", "/videos/clip.mp4"), queue.query(QueueFilter(), PageRequest(0, 10)).items.map { it.videoFile })
        assertEquals(0, service.list(caller, ArchiveQuery()).orFail().total)
    }

    @Test
    fun movingBackAPathThatIsQueuedAlreadyReturnsTheQueuedEntryAndLeavesTheArchive() {
        val archived = archivedAndRemovedFromTheQueue("/videos/clip.mp4")
        val alreadyQueued = queued("/videos/clip.mp4", JobState.PAUSED)

        val result = service.moveBack(caller, MoveBackToQueue(archived.id)).orFail()

        assertEquals(alreadyQueued.id, result.id)
        assertEquals(1, queue.query(QueueFilter(), PageRequest(0, 10)).total)
        assertEquals(0, service.list(caller, ArchiveQuery()).orFail().total)
    }

    @Test
    fun movingBackAnUnknownArchiveEntryIsNotFound() {
        val result = service.moveBack(caller, MoveBackToQueue(ArchiveEntryId(99)))

        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.ARCHIVE_ENTRY_NOT_FOUND, listOf("99"))), result)
    }

    @Test
    fun movingBackAnnouncesTheEntryLeavingTheArchiveAndEnteringTheQueue() {
        val archived = archivedAndRemovedFromTheQueue("/videos/clip.mp4")
        val received = subscribe()

        val requeued = service.moveBack(caller, MoveBackToQueue(archived.id)).orFail()

        assertEquals(
            listOf(
                "ARCHIVE_ENTRY_REMOVED archiveEntry:${archived.id.value} account-b",
                "QUEUE_ENTRY_ADDED queueEntry:${requeued.id.value} account-b",
            ),
            received.map { "${it.type} ${it.entityId} ${it.accountId?.value}" },
        )
    }

    @Test
    fun filesAddedByHandEnterTheArchiveWithoutTemplateForTheGivenAccount() {
        val added = service.add(caller, AddToArchive(TestAccounts.A.id, listOf("/videos/1.mp4", "/videos/2.mp4"))).orFail()

        assertEquals(
            listOf(
                ArchiveEntryView(added[0].id, TestAccounts.A.id, "/videos/1.mp4", null, clock.instant()),
                ArchiveEntryView(added[1].id, TestAccounts.A.id, "/videos/2.mp4", null, clock.instant()),
            ),
            service.list(caller, ArchiveQuery()).orFail().items,
        )
        assertEquals(service.list(caller, ArchiveQuery()).orFail().items, added)
    }

    /** The old app created duplicates here (DEC Q24b). */
    @Test
    fun aFileThatIsArchivedAlreadyIsNotAddedAgain() {
        service.add(caller, AddToArchive(TestAccounts.A.id, listOf("/videos/1.mp4"))).orFail()

        val added = service.add(caller, AddToArchive(TestAccounts.A.id, listOf("/videos/1.mp4", "/videos/2.mp4"))).orFail()

        assertEquals(listOf("/videos/2.mp4"), added.map { it.videoFile })
        assertEquals(listOf("/videos/1.mp4", "/videos/2.mp4"), service.list(caller, ArchiveQuery()).orFail().items.map { it.videoFile })
    }

    @Test
    fun aFileListedTwiceIsAddedOnce() {
        val added = service.add(caller, AddToArchive(TestAccounts.A.id, listOf("/videos/1.mp4", "/videos/1.mp4"))).orFail()

        assertEquals(listOf("/videos/1.mp4"), added.map { it.videoFile })
        assertEquals(1, service.list(caller, ArchiveQuery()).orFail().total)
    }

    @Test
    fun addingByHandAnnouncesEachNewArchiveEntry() {
        val received = subscribe()

        val added = service.add(caller, AddToArchive(TestAccounts.A.id, listOf("/videos/1.mp4", "/videos/2.mp4"))).orFail()

        assertEquals(
            added.map { "ARCHIVE_ENTRY_ADDED archiveEntry:${it.id.value} account-a {videoFile=${it.videoFile}}" },
            received.map { "${it.type} ${it.entityId} ${it.accountId?.value} ${it.data}" },
        )
    }

    /** DEC Q40 (overrides Q24c): a manual entry whose path matches no directory gets the empty default template. */
    @Test
    fun aFileAddedByHandOutsideEveryDirectoryGetsTheEmptyTemplateWhenMovedBack() {
        val manual = service.add(caller, AddToArchive(TestAccounts.A.id, listOf("/videos/1.mp4"))).orFail().single()

        val requeued = service.moveBack(caller, MoveBackToQueue(manual.id)).orFail()

        val empty = VideoDetails(
            category = "20", language = "de", license = License.YOUTUBE, privacy = Privacy.PRIVATE,
            embeddable = true, publicStats = false, thumbnail = "",
        )
        assertEquals(QueueEntry(TestAccounts.A.id, null, "/videos/1.mp4", id = requeued.id, version = 1, position = 1, details = empty), queue.find(requeued.id))
    }

    /** DEC Q40: a manual entry moved back gets the template of its path and the details it gives. */
    @Test
    fun aFileAddedByHandGetsTheTemplateOfItsPathWhenMovedBack() {
        val gaming = Template(TemplateId(3), TestAccounts.A.id, name = "Gaming", title = "Folge")
        val watchPaths = InMemoryWatchPathRepository().apply { add(WatchPath.newWithDefaults(TestAccounts.A.id, "/videos", gaming.id)) }
        val videos = testVideoQueuing(queue, events, InMemoryTemplateRepository(gaming), watchPaths = watchPaths)
        val withTemplates = ArchiveService(queue, archive, events, clock, FakeTransactions(), videos)
        val manual = withTemplates.add(caller, AddToArchive(TestAccounts.A.id, listOf("/videos/1.mp4"))).orFail().single()

        val requeued = withTemplates.moveBack(caller, MoveBackToQueue(manual.id)).orFail()

        assertEquals(gaming.id to "Folge", queue.find(requeued.id)!!.let { it.templateId to it.details.title })
    }

    /** DEC Q40: a video uploaded with a template comes back without its template applied again: no script runs. */
    @Test
    fun aTemplatedEntryMovedBackRunsNoScripts() {
        val scripts = FakeScriptPort()
        val templated = Template(TemplateId(2), TestAccounts.B.id, title = "<<<count()>>>")
        val withScripts = ArchiveService(queue, archive, events, clock, FakeTransactions(), testVideoQueuing(queue, events, InMemoryTemplateRepository(templated), scripts))
        val archived = withScripts.archiveSuccessful(queued("/videos/clip.mp4", JobState.SUCCESSFUL).id).orFail()

        val requeued = withScripts.moveBack(caller, MoveBackToQueue(archived.id)).orFail()

        assertEquals(TemplateId(2) to VideoDetails(), queue.find(requeued.id)!!.let { it.templateId to it.details })
        assertEquals(emptyList(), scripts.sessions)
    }

    /** DEC Q40: only the directories of the entry's own account select its template (account-scoped data). */
    @Test
    fun aDirectoryOfAnotherAccountDoesNotSelectTheTemplate() {
        val series = Template(TemplateId(4), TestAccounts.B.id, title = "Serie")
        val watchPaths = InMemoryWatchPathRepository().apply { add(WatchPath.newWithDefaults(TestAccounts.B.id, "/videos", series.id)) }
        val withTemplates = ArchiveService(queue, archive, events, clock, FakeTransactions(), testVideoQueuing(queue, events, InMemoryTemplateRepository(series), watchPaths = watchPaths))
        val manual = withTemplates.add(caller, AddToArchive(TestAccounts.A.id, listOf("/videos/1.mp4"))).orFail().single()

        val requeued = withTemplates.moveBack(caller, MoveBackToQueue(manual.id)).orFail()

        assertEquals(Triple(TestAccounts.A.id, null, ""), queue.find(requeued.id)!!.let { Triple(it.accountId, it.templateId, it.details.title) })
    }

    @Test
    fun aReaderMayListTheArchiveButNotChangeIt() {
        val port = PermissionEnforcement.protect(ArchivePort::class.java, service)
        val reader = CallerContext(CallerKind.WEB_CLIENT, setOf(Permission.READ))
        val archived = service.add(caller, AddToArchive(TestAccounts.A.id, listOf("/videos/1.mp4"))).orFail().single()
        val denied = UseCaseResult.Failure(UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("CONTROL_QUEUE")))

        assertEquals(1, port.list(reader, ArchiveQuery()).orFail().total)
        assertEquals(denied, port.add(reader, AddToArchive(TestAccounts.A.id, listOf("/videos/2.mp4"))))
        assertEquals(denied, port.delete(reader, DeleteArchiveEntry(archived.id)))
        assertEquals(denied, port.moveBack(reader, MoveBackToQueue(archived.id)))
    }

    private fun queued(videoFile: String, state: JobState, accountId: AccountId = TestAccounts.B.id): QueueEntry {
        val added = queue.add(QueueEntry(accountId, TemplateId(2), videoFile))
        val resumeData = ResumeData("handle", 10, 100, Instant.EPOCH, Instant.EPOCH)
        return queue.update(added.copy(state = state, resumeData = resumeData))!!
    }

    /** A successful upload the user then removed from the queue with "x" (DEC Q253). */
    private fun archivedAndRemovedFromTheQueue(videoFile: String): ArchiveEntryView {
        val entry = queued(videoFile, JobState.SUCCESSFUL)
        return service.archiveSuccessful(entry.id).orFail().also { queue.remove(entry.id) }
    }

    private fun subscribe(): List<Event> {
        val received = mutableListOf<Event>()
        events.subscribe(caller) { received += it }
        return received
    }

    /**
     * DEC Q253, Q254: archiving is one write now (it no longer leaves the queue, Q71's transaction is gone); an edited
     * upload that finishes again keeps its one archive entry.
     */
    @Test
    fun aSecondSuccessKeepsTheOneArchiveEntry() {
        val entry = queue.add(QueueEntry(TestAccounts.A.id, TemplateId(1), "/videos/a.mp4", state = JobState.SUCCESSFUL))
        val first = service.archiveSuccessful(entry.id).orFail()

        val second = service.archiveSuccessful(entry.id).orFail()

        assertEquals(first, second)
        assertEquals(1, archive.query(null, PageRequest(0, 10)).total)
    }

    /** spec/11, DEC Q71: leaving the archive and entering the queue happen in one transaction. */
    @Test
    fun movingAnEntryBackIsOneTransaction() {
        val archived = archive.add(ArchiveEntry(TestAccounts.A.id, "/videos/a.mp4", null, clock.instant()))
        val atTheEnd = mutableListOf<Pair<Int, String?>>()
        transactions.atEnd = { atTheEnd += archive.query(null, PageRequest(0, 10)).total to queue.findByVideoFile("/videos/a.mp4")?.videoFile }

        service.moveBack(caller, MoveBackToQueue(archived.id)).orFail()

        assertEquals(listOf<Pair<Int, String?>>(0 to "/videos/a.mp4"), atTheEnd)
    }
}
