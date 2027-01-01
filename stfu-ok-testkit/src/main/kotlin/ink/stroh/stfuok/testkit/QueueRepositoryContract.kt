package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.DetailField
import ink.stroh.stfuok.core.domain.JobError
import ink.stroh.stfuok.core.domain.JobNotice
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.License
import ink.stroh.stfuok.core.domain.NotificationEvent
import ink.stroh.stfuok.core.domain.NotificationSettings
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.Privacy
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.domain.QueueFilter
import ink.stroh.stfuok.core.domain.ResumeData
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.UploadStep
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Contract every [QueueRepository] implementation must fulfil (the fake and the real adapters). */
abstract class QueueRepositoryContract {

    protected abstract fun createRepository(): QueueRepository

    private val accountA = TestAccounts.A.id
    private val accountB = TestAccounts.B.id

    @Test
    fun anAddedEntryGetsItsOwnIdAndTheFirstVersion() {
        val repository = createRepository()
        val first = repository.add(entry(accountA, "/videos/1.mp4"))
        val second = repository.add(entry(accountA, "/videos/2.mp4"))

        assertEquals(entry(accountA, "/videos/1.mp4").copy(id = first.id, version = 1, position = first.position), repository.find(first.id))
        assertEquals(listOf(1L, 1L), listOf(first.version, second.version))
        assertEquals(2, setOf(first.id, second.id).size)
    }

    /** DEC N1: a new entry goes to the end of the whole queue, whatever its account; its position is kept by updates. */
    @Test
    fun aNewEntryGoesToTheEndOfTheQueue() {
        val repository = createRepository()
        val first = repository.add(entry(accountA, "/videos/1.mp4"))
        val second = repository.add(entry(accountB, "/videos/2.mp4"))
        val third = repository.add(entry(accountA, "/videos/3.mp4"))
        repository.update(second.copy(state = JobState.PAUSED))

        assertTrue(first.position < second.position && second.position < third.position, "positions ${listOf(first, second, third).map { it.position }}")
        assertEquals(listOf(first.position, second.position, third.position), listOf(first, second, third).map { repository.find(it.id)?.position })
    }

    /** DEC N2: two entries swap their places in one write, both as their next version; the queue order follows. */
    @Test
    fun twoSwappedEntriesChangePlacesInTheQueue() {
        val repository = createRepository()
        val first = repository.add(entry(accountA, "/videos/1.mp4"))
        val second = repository.add(entry(accountB, "/videos/2.mp4"))
        repository.add(entry(accountA, "/videos/3.mp4"))

        val swapped = repository.swapOrder(first, second)

        assertEquals(first.copy(version = 2, position = second.position) to second.copy(version = 2, position = first.position), swapped)
        assertEquals<List<QueueEntry?>?>(swapped?.toList(), listOf(repository.find(first.id), repository.find(second.id)))
        assertEquals(listOf("/videos/2.mp4", "/videos/1.mp4", "/videos/3.mp4"), repository.query(QueueFilter(), PageRequest(0, 10)).items.map { it.videoFile })
    }

    /** DEC N2: the entry before or after another one in the order of the whole queue, whatever its account or state. */
    @Test
    fun theNeighbourIsTheEntryBeforeOrAfterInTheWholeQueue() {
        val repository = createRepository()
        val first = repository.add(entry(accountA, "/videos/1.mp4"))
        val second = repository.add(entry(accountB, "/videos/2.mp4"))
        val third = repository.update(repository.add(entry(accountA, "/videos/3.mp4")).copy(state = JobState.SUCCESSFUL))!!
        val (movedUp, movedDown) = repository.swapOrder(third, second)!!

        assertEquals(listOf(first, movedUp), listOf(repository.neighbour(movedUp.id, up = true), repository.neighbour(movedDown.id, up = true)))
        assertEquals(listOf(movedDown, movedUp), listOf(repository.neighbour(movedUp.id, up = false), repository.neighbour(first.id, up = false)))
        assertEquals(listOf(null, null, null), listOf(repository.neighbour(first.id, up = true), repository.neighbour(movedDown.id, up = false), repository.neighbour(QueueEntryId(99), up = true)))
    }

    /** DEC N2: a swap based on an outdated version of either entry changes nothing (optimistic concurrency). */
    @Test
    fun aSwapBasedOnAnOutdatedVersionChangesNothing() {
        val repository = createRepository()
        val first = repository.add(entry(accountA, "/videos/1.mp4"))
        val second = repository.add(entry(accountA, "/videos/2.mp4"))
        val current = repository.update(second.copy(state = JobState.PAUSED))

        assertNull(repository.swapOrder(first, second))
        assertNull(repository.swapOrder(current!!, first.copy(version = 7)))
        assertEquals(listOf(first, current), listOf(repository.find(first.id), repository.find(second.id)))
    }

    @Test
    fun anUpdateIsStoredAsTheNextVersion() {
        val repository = createRepository()
        val added = repository.add(entry(accountA, "/videos/1.mp4"))

        val updated = repository.update(added.copy(state = JobState.PAUSED))

        assertEquals(added.copy(state = JobState.PAUSED, version = 2), updated)
        assertEquals(updated, repository.find(added.id))
    }

    /** DEC Q143, M2: the time a waiting job tries again is stored (milliseconds, Q68). */
    @Test
    fun theRetryTimeOfAWaitingEntryIsStored() {
        val repository = createRepository()
        val added = repository.add(entry(accountA, "/videos/1.mp4"))

        val waiting = repository.update(added.copy(state = JobState.BROKE, retryAt = java.time.Instant.parse("2026-01-16T08:17:00.123Z")))

        assertEquals(waiting, repository.find(added.id))
        assertEquals(java.time.Instant.parse("2026-01-16T08:17:00.123Z"), repository.find(added.id)!!.retryAt)
    }

    @Test
    fun anUpdateBasedOnAnOutdatedVersionIsRejected() {
        val repository = createRepository()
        val added = repository.add(entry(accountA, "/videos/1.mp4"))
        val current = repository.update(added.copy(state = JobState.PAUSED))

        assertNull(repository.update(added.copy(state = JobState.CANCELED)))
        assertEquals(current, repository.find(added.id))
    }

    @Test
    fun anUpdateOfAnUnknownEntryIsRejected() {
        val repository = createRepository()

        assertNull(repository.update(entry(accountA, "/videos/1.mp4").copy(id = QueueEntryId(99), version = 1)))
    }

    @Test
    fun aRemovedEntryIsGoneAndTheOthersStay() {
        val repository = createRepository()
        val removed = repository.add(entry(accountA, "/videos/1.mp4"))
        val kept = repository.add(entry(accountA, "/videos/2.mp4"))

        repository.remove(removed.id)

        assertNull(repository.find(removed.id))
        assertEquals(kept, repository.find(kept.id))
    }

    @Test
    fun anEntryIsFoundByItsExactVideoFile() {
        val repository = createRepository()
        repository.add(entry(accountA, "/videos/1.mp4"))
        val wanted = repository.add(entry(accountA, "/videos/2.mp4"))

        assertEquals(wanted, repository.findByVideoFile("/videos/2.mp4"))
        assertNull(repository.findByVideoFile("/videos/3.mp4"))
    }

    @Test
    fun withoutFilterAllEntriesAreReturnedInQueueOrder() {
        val repository = createRepository()
        listOf("/videos/z.mp4", "/videos/a.mp4", "/videos/m.mp4").forEach { repository.add(entry(accountA, it)) }

        val page = repository.query(QueueFilter(), PageRequest(0, 10))

        assertEquals(listOf("/videos/z.mp4", "/videos/a.mp4", "/videos/m.mp4"), page.items.map { it.videoFile })
        assertEquals(3, page.total)
    }

    @Test
    fun theQueueCanBeFilteredByAccount() {
        val repository = createRepository()
        repository.add(entry(accountA, "/videos/a1.mp4"))
        repository.add(entry(accountB, "/videos/b1.mp4"))
        repository.add(entry(accountA, "/videos/a2.mp4"))

        val page = repository.query(QueueFilter(accountId = accountA), PageRequest(0, 10))

        assertEquals(listOf("/videos/a1.mp4", "/videos/a2.mp4"), page.items.map { it.videoFile })
        assertEquals(2, page.total)
    }

    @Test
    fun theQueueCanBeFilteredByStates() {
        val repository = createRepository()
        repository.add(entry(accountA, "/videos/1.mp4"))
        val paused = repository.add(entry(accountA, "/videos/2.mp4"))
        repository.update(paused.copy(state = JobState.PAUSED))
        val failed = repository.add(entry(accountA, "/videos/3.mp4"))
        repository.update(failed.copy(state = JobState.ERROR))

        val page = repository.query(QueueFilter(states = setOf(JobState.PAUSED, JobState.ERROR)), PageRequest(0, 10))

        assertEquals(listOf("/videos/2.mp4", "/videos/3.mp4"), page.items.map { it.videoFile })
    }

    @Test
    fun aPageHoldsPartOfTheMatchesAndCountsAllOfThem() {
        val repository = createRepository()
        (1..5).forEach { repository.add(entry(accountA, "/videos/$it.mp4")) }

        val page = repository.query(QueueFilter(), PageRequest(offset = 1, limit = 2))

        assertEquals(listOf("/videos/2.mp4", "/videos/3.mp4"), page.items.map { it.videoFile })
        assertEquals(5, page.total)
    }

    /** The case rule holds for letters beyond ASCII too (umlauts in German file names). */
    @Test
    fun theCaseRuleHoldsForUmlauts() {
        val repository = createRepository()
        repository.add(entry(accountA, "/videos/Ärger.mp4"))

        assertEquals(setOf("/videos/ärger.mp4"), repository.findVideoFiles(listOf("/videos/ärger.mp4"), caseSensitive = false))
        assertEquals(emptySet(), repository.findVideoFiles(listOf("/videos/ärger.mp4"), caseSensitive = true))
    }

    @Test
    fun storedVideoFilesAreFoundInOneLookupWithTheCaseRule() {
        val repository = createRepository()
        repository.add(entry(accountA, "/videos/A.mp4"))
        repository.add(entry(accountA, "/videos/b.mp4"))
        val candidates = listOf("/videos/a.mp4", "/videos/b.mp4", "/videos/c.mp4")

        assertEquals(setOf("/videos/b.mp4"), repository.findVideoFiles(candidates, caseSensitive = true))
        assertEquals(setOf("/videos/a.mp4", "/videos/b.mp4"), repository.findVideoFiles(candidates, caseSensitive = false))
    }

    /** Every value of an entry survives storing it, its resume data and the order of its tags included. */
    @Test
    fun everyValueOfAnEntrySurvivesStoringIt() {
        val repository = createRepository()
        val full = QueueEntry(
            accountA, TemplateId(1), "/videos/Folge 1.mp4", state = JobState.PAUSED, skipped = true,
            resumeData = ResumeData("session-1", 1_048_576, 5_000_000, Instant.parse("2026-01-01T09:00:00Z"), Instant.parse("2026-01-01T10:00:00.123Z")),
            details = VideoDetails(
                title = "Folge 1", description = "Beschreibung", tags = listOf("zwei", "eins"), category = "20", language = "de",
                license = License.CREATIVE_COMMONS, privacy = Privacy.UNLISTED, publishAt = Instant.parse("2026-01-05T17:00:00Z"),
                embeddable = false, publicStats = true, thumbnail = "/thumbs/1.png", playlistId = "PL1", playlistViaService = true,
                notifySubscribers = false, autoLevels = true, stabilize = true, madeForKids = true,
            ),
            playlistServiceTaskId = 42,
            videoId = "vid-1", error = JobError.UPLOAD_FAILED, doneSteps = setOf(UploadStep.VIDEO, UploadStep.THUMBNAIL),
            notice = JobNotice.RESTARTED_FILE_CHANGED, moveTarget = "/done", runsCleanup = false,
            notifications = NotificationSettings(desktop = setOf(NotificationEvent.VIDEO_FOUND), mail = setOf(NotificationEvent.UPLOAD_FAILED), mailReceiver = "me@example.org"),
            uploadStarted = true, changedDetails = setOf(DetailField.TITLE, DetailField.PUBLISH_AT),
        )

        val added = repository.add(full)
        val changed = added.copy(details = full.details.copy(tags = listOf("drei")), doneSteps = setOf(UploadStep.DETAILS), changedDetails = setOf(DetailField.TAGS))
        val updated = repository.update(changed)

        assertEquals(full.copy(id = added.id, version = 1, position = added.position), added)
        assertEquals(changed.copy(version = 2), repository.find(added.id))
        assertEquals(updated, repository.find(added.id))
    }

    /** spec/11: resume data is replaced with every confirmed part and removed when cleared. */
    @Test
    fun resumeDataIsReplacedAndCleared() {
        val repository = createRepository()
        val resume = ResumeData("session-1", 256, 1024, Instant.parse("2026-01-01T09:00:00Z"), Instant.parse("2026-01-01T10:00:00Z"))
        val added = repository.add(entry(accountA, "/videos/1.mp4").copy(resumeData = resume))

        val moved = repository.update(added.copy(resumeData = resume.copy(confirmedBytes = 512)))!!
        val movedOn = repository.find(added.id)?.resumeData
        repository.update(moved.copy(resumeData = null))

        assertEquals(512, movedOn?.confirmedBytes)
        assertNull(repository.find(added.id)?.resumeData)
    }

    /** What add and update return is what is found later, even for times below a millisecond. */
    @Test
    fun anEntryIsFoundExactlyAsAddAndUpdateReturnedIt() {
        val repository = createRepository()
        val fine = Instant.parse("2026-01-01T10:00:00.123456789Z")
        val resume = ResumeData("session-1", 256, 1024, fine, fine)

        val added = repository.add(entry(accountA, "/videos/1.mp4").copy(resumeData = resume, details = VideoDetails(publishAt = fine)))
        val foundAfterAdd = repository.find(added.id)
        val updated = repository.update(added.copy(resumeData = resume.copy(updatedAt = fine.plusNanos(1))))

        assertEquals(added, foundAfterAdd)
        assertEquals(updated, repository.find(added.id))
    }

    /** DEC Q252: the resume data of an upload is saved and cleared on its own; the entry's version stays. */
    @Test
    fun resumeDataIsSavedWithoutANewVersion() {
        val repository = createRepository()
        val added = repository.add(entry(accountA, "/videos/1.mp4"))
        val resume = ResumeData("session-1", 262_144, 5_000_000, Instant.parse("2026-01-01T09:00:00Z"), Instant.parse("2026-01-01T10:00:00Z"))

        repository.saveResumeData(added.id, resume)
        val saved = repository.find(added.id)
        repository.saveResumeData(added.id, null)

        assertEquals(added.copy(resumeData = resume), saved)
        assertEquals(added, repository.find(added.id))
    }

    protected fun entry(accountId: AccountId, videoFile: String) = QueueEntry(accountId, TemplateId(1), videoFile)
}
