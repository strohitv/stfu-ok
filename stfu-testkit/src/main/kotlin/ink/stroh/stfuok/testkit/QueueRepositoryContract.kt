package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.QueueEntry
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.domain.QueueFilter
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.outbound.QueueRepository
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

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

        assertEquals(entry(accountA, "/videos/1.mp4").copy(id = first.id, version = 1), repository.find(first.id))
        assertEquals(listOf(1L, 1L), listOf(first.version, second.version))
        assertEquals(2, setOf(first.id, second.id).size)
    }

    @Test
    fun anUpdateIsStoredAsTheNextVersion() {
        val repository = createRepository()
        val added = repository.add(entry(accountA, "/videos/1.mp4"))

        val updated = repository.update(added.copy(state = JobState.PAUSED))

        assertEquals(added.copy(state = JobState.PAUSED, version = 2), updated)
        assertEquals(updated, repository.find(added.id))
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

    @Test
    fun storedVideoFilesAreFoundInOneLookupWithTheCaseRule() {
        val repository = createRepository()
        repository.add(entry(accountA, "/videos/A.mp4"))
        repository.add(entry(accountA, "/videos/b.mp4"))
        val candidates = listOf("/videos/a.mp4", "/videos/b.mp4", "/videos/c.mp4")

        assertEquals(setOf("/videos/b.mp4"), repository.findVideoFiles(candidates, caseSensitive = true))
        assertEquals(setOf("/videos/a.mp4", "/videos/b.mp4"), repository.findVideoFiles(candidates, caseSensitive = false))
    }

    protected fun entry(accountId: AccountId, videoFile: String) = QueueEntry(accountId, TemplateId(1), videoFile)
}
