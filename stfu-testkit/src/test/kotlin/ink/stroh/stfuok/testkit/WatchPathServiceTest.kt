package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.WatchPathService
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.inbound.AddWatchPath
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class WatchPathServiceTest {

    private val caller = CallerContext.LOCAL_DESKTOP
    private val events = EventBus(MutableClock())
    private val accountA = TestAccounts.A.id
    private val accountB = TestAccounts.B.id
    private val service = WatchPathService(InMemoryWatchPathRepository(), events, PathRules.LINUX)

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

    @Test
    fun addingADirectoryPublishesAnEventForIt() {
        val received = mutableListOf<Event>()
        events.subscribe(caller) { received += it }

        val added = service.add(caller, AddWatchPath(accountA, "/videos/new", TemplateId(1))).orFail()

        assertEquals(
            listOf("WATCH_PATH_ADDED watchPath:${added.id.value} ${accountA.value} /videos/new"),
            received.map { "${it.type} ${it.entityId} ${it.accountId?.value} ${it.data["directory"]}" },
        )
    }

    /** DEC Q156, T1: a blank or relative directory is refused; nothing is stored and no event is sent. */
    @Test
    fun addRefusesABlankOrRelativeDirectory() {
        val received = mutableListOf<Event>()
        events.subscribe(caller) { received += it }

        val results = listOf("", "  ", "videos/new").map { service.add(caller, AddWatchPath(accountA, it, TemplateId(1))) }

        assertEquals(List(3) { UseCaseResult.Failure(UseCaseError(ErrorCode.WATCH_PATH_INVALID)) }, results)
        assertEquals(emptyList(), service.list(caller, accountA).orFail())
        assertEquals(emptyList(), received)
    }
}
