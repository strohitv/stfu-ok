package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.WatchPathService
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.inbound.AddWatchPath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class WatchPathServiceTest {

    private val accountA = AccountId("account-a")
    private val accountB = AccountId("account-b")
    private val service = WatchPathService(InMemoryWatchPathRepository())

    @Test
    fun listIsEmptyForAnAccountWithoutDirectories() {
        assertEquals(emptyList(), service.list(accountA))
    }

    @Test
    fun directoriesOfAnotherAccountAreNotListed() {
        service.add(AddWatchPath(accountA, "/videos/a", TemplateId(1)))
        service.add(AddWatchPath(accountB, "/videos/b", TemplateId(2)))

        assertEquals(listOf("/videos/a"), service.list(accountA).map { it.directory })
    }

    @Test
    fun listKeepsTheOrderInWhichDirectoriesWereAdded() {
        service.add(AddWatchPath(accountA, "/videos/z", TemplateId(1)))
        service.add(AddWatchPath(accountA, "/videos/a", TemplateId(1)))
        service.add(AddWatchPath(accountA, "/videos/m", TemplateId(1)))

        assertEquals(listOf("/videos/z", "/videos/a", "/videos/m"), service.list(accountA).map { it.directory })
    }

    @Test
    fun addReturnsTheStoredEntryWithItsId() {
        val first = service.add(AddWatchPath(accountA, "/videos/first", TemplateId(1)))
        val second = service.add(AddWatchPath(accountA, "/videos/second", TemplateId(1)))

        assertNotEquals(first.id, second.id)
        assertEquals(listOf(first, second), service.list(accountA))
    }
}
