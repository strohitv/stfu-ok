package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.ArchiveEntry
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.outbound.ArchiveRepository
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Contract every [ArchiveRepository] implementation must fulfil (the fake and the real adapters). */
abstract class ArchiveRepositoryContract {

    protected abstract fun createRepository(): ArchiveRepository

    private val accountA = TestAccounts.A.id
    private val accountB = TestAccounts.B.id

    @Test
    fun anAddedEntryGetsItsOwnIdAndIsFoundByIt() {
        val repository = createRepository()
        val first = repository.add(entry(accountA, "/videos/1.mp4"))
        val second = repository.add(entry(accountA, "/videos/2.mp4", templateId = null))

        assertEquals(entry(accountA, "/videos/1.mp4").copy(id = first.id), repository.find(first.id))
        assertEquals(entry(accountA, "/videos/2.mp4", templateId = null).copy(id = second.id), repository.find(second.id))
        assertEquals(2, setOf(first.id, second.id).size)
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
    fun withoutAccountAllEntriesAreReturnedInArchiveOrder() {
        val repository = createRepository()
        listOf("/videos/z.mp4", "/videos/a.mp4", "/videos/m.mp4").forEach { repository.add(entry(accountA, it)) }

        val page = repository.query(null, PageRequest(0, 10))

        assertEquals(listOf("/videos/z.mp4", "/videos/a.mp4", "/videos/m.mp4"), page.items.map { it.videoFile })
        assertEquals(3, page.total)
    }

    @Test
    fun theArchiveCanBeFilteredByAccount() {
        val repository = createRepository()
        repository.add(entry(accountA, "/videos/a1.mp4"))
        repository.add(entry(accountB, "/videos/b1.mp4"))
        repository.add(entry(accountA, "/videos/a2.mp4"))

        val page = repository.query(accountA, PageRequest(0, 10))

        assertEquals(listOf("/videos/a1.mp4", "/videos/a2.mp4"), page.items.map { it.videoFile })
        assertEquals(2, page.total)
    }

    @Test
    fun aPageHoldsPartOfTheMatchesAndCountsAllOfThem() {
        val repository = createRepository()
        (1..5).forEach { repository.add(entry(accountA, "/videos/$it.mp4")) }

        val page = repository.query(null, PageRequest(offset = 1, limit = 2))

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
    fun archivedVideoFilesAreFoundInOneLookupWithTheCaseRule() {
        val repository = createRepository()
        repository.add(entry(accountA, "/videos/A.mp4"))
        repository.add(entry(accountA, "/videos/b.mp4"))
        val candidates = listOf("/videos/a.mp4", "/videos/b.mp4", "/videos/c.mp4")

        assertEquals(setOf("/videos/b.mp4"), repository.findVideoFiles(candidates, caseSensitive = true))
        assertEquals(setOf("/videos/a.mp4", "/videos/b.mp4"), repository.findVideoFiles(candidates, caseSensitive = false))
    }

    /** What add returns is what is found later, even for a time below a millisecond (spec/11 storage precision). */
    @Test
    fun anAddedEntryIsFoundExactlyAsAddReturnedIt() {
        val repository = createRepository()

        val added = repository.add(ArchiveEntry(accountA, "/videos/1.mp4", TemplateId(1), Instant.parse("2026-01-01T10:00:00.123456789Z")))

        assertEquals(added, repository.find(added.id))
    }

    /** The archive tab shows the uploaded video's title (DEC Q199); hand-added files have none. */
    @Test
    fun theTitleIsStoredOrNone() {
        val repository = createRepository()

        val titled = repository.add(entry(accountA, "/videos/1.mp4").copy(title = "Mein Video"))
        val untitled = repository.add(entry(accountA, "/videos/2.mp4"))

        assertEquals(listOf("Mein Video", null), listOf(titled, untitled).map { repository.find(it.id)?.title })
        assertEquals(listOf("Mein Video", null), repository.query(accountA, PageRequest(0, 10)).items.map { it.title })
    }

    /** DEC Q175, F14: entries of a deleted template keep no reference to it; others keep theirs. */
    @Test
    fun forgettingATemplateClearsItsReferences() {
        val repository = createRepository()
        val entry = repository.add(entry(accountA, "/videos/1.mp4", TemplateId(1)))

        repository.forgetTemplate(TemplateId(99))
        val otherForgotten = repository.find(entry.id)?.templateId
        repository.forgetTemplate(TemplateId(1))

        assertEquals(listOf(TemplateId(1), null), listOf(otherForgotten, repository.find(entry.id)?.templateId))
    }

    private fun entry(accountId: AccountId, videoFile: String, templateId: TemplateId? = TemplateId(1)) =
        ArchiveEntry(accountId, videoFile, templateId, Instant.parse("2026-01-02T03:04:05Z"))
}
