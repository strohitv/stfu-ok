package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.SearchOrder
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.domain.WatchPathId
import ink.stroh.stfuok.core.port.outbound.WatchPathRepository
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

/** Contract every [WatchPathRepository] implementation must fulfil (the fake and the real adapters). */
abstract class WatchPathRepositoryContract {

    protected abstract fun createRepository(): WatchPathRepository

    private val accountA = AccountId("account-a")
    private val accountB = AccountId("account-b")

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

    private fun path(accountId: AccountId, directory: String) = WatchPath(
        id = WatchPathId(0),
        accountId = accountId,
        directory = directory,
        templateId = TemplateId(1),
        filterPatterns = "*.mp4;*.mkv",
        recursive = false,
        includeHidden = false,
        inactive = false,
        searchOrder = SearchOrder.NAME_ASCENDING,
        moveAfterUpload = false,
    )
}
