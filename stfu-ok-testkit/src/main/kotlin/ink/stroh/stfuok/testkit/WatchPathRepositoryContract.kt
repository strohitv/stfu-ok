package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.DetectedFile
import ink.stroh.stfuok.core.domain.SearchOrder
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.domain.WatchPathId
import ink.stroh.stfuok.core.port.outbound.WatchPathRepository
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Contract every [WatchPathRepository] implementation must fulfil (the fake and the real adapters). */
abstract class WatchPathRepositoryContract {

    protected abstract fun createRepository(): WatchPathRepository

    private val accountA = TestAccounts.A.id
    private val accountB = TestAccounts.B.id

    @Test
    fun storedEntriesAreReturnedForTheirAccountOnly() {
        val repository = createRepository()
        val a = repository.add(path(accountA, "/videos/a"))
        repository.add(path(accountB, "/videos/b"))

        assertEquals(listOf(a), repository.findByAccount(accountA))
    }

    @Test
    fun entriesAreReturnedInInsertionOrder() {
        val repository = createRepository()
        repository.add(path(accountA, "/videos/z"))
        repository.add(path(accountA, "/videos/a"))

        assertEquals(listOf("/videos/z", "/videos/a"), repository.findByAccount(accountA).map { it.directory })
    }

    @Test
    fun everyStoredEntryGetsADifferentId() {
        val repository = createRepository()
        val ids = (1..3).map { repository.add(path(accountA, "/videos/$it")).id }

        assertEquals(3, ids.toSet().size)
    }

    @Test
    fun anUnknownAccountHasNoEntries() {
        val repository = createRepository()
        repository.add(path(accountA, "/videos/a"))

        assertEquals(emptyList(), repository.findByAccount(AccountId("unknown")))
    }

    @Test
    fun anEntryIsFoundByItsIdAndAnUnknownIdFindsNothing() {
        val repository = createRepository()
        repository.add(path(accountA, "/videos/a"))
        val wanted = repository.add(path(accountB, "/videos/b"))

        assertEquals(wanted, repository.find(wanted.id))
        assertNull(repository.find(WatchPathId(99)))
    }

    /** DEC Q47k: all accounts, in insertion order. */
    @Test
    fun allEntriesOfAllAccountsAreFoundInInsertionOrder() {
        val repository = createRepository()
        repository.add(path(accountB, "/videos/b"))
        repository.add(path(accountA, "/videos/a"))

        assertEquals(listOf("/videos/b", "/videos/a"), repository.findAll().map { it.directory })
    }

    /** DEC Q155: update stores every setting of an entry; the others stay as they are; an unknown id gives null. */
    @Test
    fun updateStoresEverySettingOfTheEntry() {
        val repository = createRepository()
        val changed = repository.add(path(accountA, "/videos/a"))
        val other = repository.add(path(accountA, "/videos/b"))
        val wanted = changed.copy(
            directory = "/videos/renamed", filterPatterns = "*.mov", recursive = true, includeHidden = true, inactive = true,
            searchOrder = SearchOrder.SIZE_LARGEST_FIRST, moveAfterUpload = true, moveTarget = "/videos/done",
        )

        assertEquals(wanted, repository.update(wanted))
        assertEquals(listOf(wanted, other), repository.findByAccount(accountA))
        assertNull(repository.update(wanted.copy(id = WatchPathId(99))))
    }

    /** DEC Q155: remove deletes one entry (false for an unknown id); removeAll the entries of one account only. */
    @Test
    fun removeDeletesOneEntryAndRemoveAllTheEntriesOfAnAccount() {
        val repository = createRepository()
        val first = repository.add(path(accountA, "/videos/1"))
        val second = repository.add(path(accountA, "/videos/2"))
        val third = repository.add(path(accountA, "/videos/3"))
        val ofB = repository.add(path(accountB, "/videos/b"))

        assertEquals(true, repository.remove(second.id))
        assertEquals(false, repository.remove(second.id))
        assertEquals(listOf(first, third), repository.findByAccount(accountA))

        assertEquals(listOf(first, third), repository.removeAll(accountA))
        assertEquals(listOf(ofB), repository.findAll())
    }

    /** DEC Q157: swapping changes the stored order of both lists; a new entry still goes to the end. */
    @Test
    fun swappingOrdersChangesTheListsAndANewEntryGoesToTheEnd() {
        val repository = createRepository()
        val first = repository.add(path(accountA, "/videos/1"))
        val ofB = repository.add(path(accountB, "/videos/b"))
        val second = repository.add(path(accountA, "/videos/2"))

        repository.swapOrder(first.id, second.id)
        val third = repository.add(path(accountA, "/videos/3"))

        assertEquals(listOf(second, first, third), repository.findByAccount(accountA))
        assertEquals(listOf(second, ofB, first, third), repository.findAll())
    }

    /** DEC Q164: an entry may use the empty default template, which is never stored itself. */
    @Test
    fun anEntryMayUseTheEmptyDefaultTemplate() {
        val repository = createRepository()
        val added = repository.add(path(accountA, "/videos/a").copy(templateId = Template.EMPTY_ID))
        val other = repository.add(path(accountA, "/videos/b"))

        repository.update(other.copy(templateId = Template.EMPTY_ID))

        assertEquals(listOf(Template.EMPTY_ID, Template.EMPTY_ID), repository.findByAccount(accountA).map { it.templateId })
        assertEquals(added, repository.find(added.id))
    }

    /** DEC Q159: the last detected file is stored with its time (milliseconds); update keeps it; an unknown id is ignored. */
    @Test
    fun theLastDetectedFileIsStoredAndKeptByUpdates() {
        val repository = createRepository()
        val added = repository.add(path(accountA, "/videos/a"))
        val detected = DetectedFile("/videos/a/folge-1.mp4", Instant.parse("2026-12-17T10:15:30.123Z"))

        repository.saveLastDetected(added.id, detected)
        repository.saveLastDetected(WatchPathId(99), detected)
        repository.update(added.copy(filterPatterns = "*.mov"))

        assertEquals(added.copy(filterPatterns = "*.mov", lastDetected = detected), repository.find(added.id))
        assertEquals(listOf(added.id), repository.findAll().map { it.id })
    }

    private fun path(accountId: AccountId, directory: String) =
        WatchPath.newWithDefaults(accountId, directory, TemplateId(1))
}
