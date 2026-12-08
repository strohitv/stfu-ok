package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.WatchPathService
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.inbound.AddWatchPath
import ink.stroh.stfuok.core.port.inbound.CallerContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class WatchPathServiceTest {

    private val caller = CallerContext.LOCAL_DESKTOP
    private val accountA = TestAccounts.A.id
    private val accountB = TestAccounts.B.id
    private val service = WatchPathService(InMemoryWatchPathRepository())

    @Test
    fun listIsEmptyForAnAccountWithoutDirectories() {
        assertEquals(emptyList(), service.list(caller, accountA).orFail())
    }

    @Test
    fun directoriesOfAnotherAccountAreNotListed() {
        service.add(caller, AddWatchPath(accountA, "/videos/a", TemplateId(1))).orFail()
        service.add(caller, AddWatchPath(accountB, "/videos/b", TemplateId(2))).orFail()

        assertEquals(listOf("/videos/a"), service.list(caller, accountA).orFail().map { it.directory })
    }

    @Test
    fun listKeepsTheOrderInWhichDirectoriesWereAdded() {
        service.add(caller, AddWatchPath(accountA, "/videos/z", TemplateId(1))).orFail()
        service.add(caller, AddWatchPath(accountA, "/videos/a", TemplateId(1))).orFail()
        service.add(caller, AddWatchPath(accountA, "/videos/m", TemplateId(1))).orFail()

        assertEquals(listOf("/videos/z", "/videos/a", "/videos/m"), service.list(caller, accountA).orFail().map { it.directory })
    }

    @Test
    fun addReturnsTheStoredEntryWithItsId() {
        val first = service.add(caller, AddWatchPath(accountA, "/videos/first", TemplateId(1))).orFail()
        val second = service.add(caller, AddWatchPath(accountA, "/videos/second", TemplateId(1))).orFail()

        assertNotEquals(first.id, second.id)
        assertEquals(listOf(first, second), service.list(caller, accountA).orFail())
    }
}
