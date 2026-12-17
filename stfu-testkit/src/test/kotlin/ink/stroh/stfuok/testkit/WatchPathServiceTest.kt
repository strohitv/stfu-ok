package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.PermissionEnforcement
import ink.stroh.stfuok.core.application.WatchPathService
import ink.stroh.stfuok.core.domain.DetectedFile
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.SearchOrder
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPathId
import ink.stroh.stfuok.core.port.inbound.AddWatchPath
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CallerKind
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.MoveDirection
import ink.stroh.stfuok.core.port.inbound.MoveWatchPath
import ink.stroh.stfuok.core.port.inbound.Permission
import ink.stroh.stfuok.core.port.inbound.WatchPathPort
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UpdateWatchPath
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.inbound.WatchPathView
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class WatchPathServiceTest {

    private val caller = CallerContext.LOCAL_DESKTOP
    private val events = EventBus(MutableClock())
    private val accountA = TestAccounts.A.id
    private val accountB = TestAccounts.B.id
    private val templates = InMemoryTemplateRepository(Template(TemplateId(1), accountA), Template(TemplateId(2), accountB))
    private val repository = InMemoryWatchPathRepository()
    private val service = WatchPathService(repository, events, PathRules.LINUX, templates)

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

    /** DEC Q156, Q26: a directory the account already watches is refused, case-sensitive on Linux only. */
    @Test
    fun addRefusesADirectoryTheAccountAlreadyWatches() {
        val windows = WatchPathService(InMemoryWatchPathRepository(), events, PathRules.WINDOWS, templates)
        service.add(caller, AddWatchPath(accountA, "/videos/a", TemplateId(1))).orFail()
        windows.add(caller, AddWatchPath(accountA, "C:\\Videos", TemplateId(1))).orFail()

        val duplicate = service.add(caller, AddWatchPath(accountA, "/videos/a", TemplateId(1)))
        val otherCase = service.add(caller, AddWatchPath(accountA, "/Videos/A", TemplateId(1)))
        val otherAccount = service.add(caller, AddWatchPath(accountB, "/videos/a", TemplateId(2)))
        val windowsCase = windows.add(caller, AddWatchPath(accountA, "c:\\videos", TemplateId(1)))

        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.WATCH_PATH_DUPLICATE, listOf("/videos/a"))), duplicate)
        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.WATCH_PATH_DUPLICATE, listOf("c:\\videos"))), windowsCase)
        assertEquals(listOf("/videos/a", "/Videos/A"), service.list(caller, accountA).orFail().map { it.directory })
        assertEquals("/videos/a", otherAccount.orFail().directory)
    }

    /** DEC Q156, Q164: the template must be the account's own or the empty default template. */
    @Test
    fun addRefusesATemplateThatIsNotTheAccounts() {
        val unknown = service.add(caller, AddWatchPath(accountA, "/videos/a", TemplateId(9)))
        val foreign = service.add(caller, AddWatchPath(accountA, "/videos/a", TemplateId(2)))
        val empty = service.add(caller, AddWatchPath(accountA, "/videos/a", Template.EMPTY_ID))

        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.TEMPLATE_NOT_FOUND, listOf("9"))), unknown)
        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.TEMPLATE_NOT_FOUND, listOf("2"))), foreign)
        assertEquals(listOf(empty.orFail()), service.list(caller, accountA).orFail())
    }

    /** DEC Q155: update changes every setting, keeps the account, returns the view with the move target, announces it. */
    @Test
    fun updateChangesEverySettingAndAnnouncesIt() {
        val added = service.add(caller, AddWatchPath(accountA, "/videos/a", TemplateId(1))).orFail()
        val received = mutableListOf<Event>()
        events.subscribe(caller) { received += it }

        val updated = service.update(
            caller,
            UpdateWatchPath(
                added.id, "/videos/renamed", Template.EMPTY_ID, "*.mov", recursive = true, includeHidden = true, inactive = true,
                searchOrder = SearchOrder.SIZE_LARGEST_FIRST, moveAfterUpload = true, moveTarget = "/videos/done",
            ),
        ).orFail()

        val expected = WatchPathView(
            added.id, accountA, "/videos/renamed", Template.EMPTY_ID, "*.mov", recursive = true, includeHidden = true,
            inactive = true, searchOrder = SearchOrder.SIZE_LARGEST_FIRST, moveAfterUpload = true, moveTarget = "/videos/done",
        )
        assertEquals(expected, updated)
        assertEquals(listOf(expected), service.list(caller, accountA).orFail())
        assertEquals(
            listOf("WATCH_PATH_CHANGED watchPath:${added.id.value} ${accountA.value} /videos/renamed"),
            received.map { "${it.type} ${it.entityId} ${it.accountId?.value} ${it.data["directory"]}" },
        )
        assertEquals(
            UseCaseResult.Failure(UseCaseError(ErrorCode.WATCH_PATH_NOT_FOUND, listOf("99"))),
            service.update(caller, UpdateWatchPath(WatchPathId(99), "/videos/x", TemplateId(1))),
        )
    }

    /** DEC T3: recursive first, then hidden; searching hidden directories means descending into them. */
    @Test
    fun updateTurnsRecursionOnForHiddenDirectories() {
        val added = service.add(caller, AddWatchPath(accountA, "/videos/a", TemplateId(1))).orFail()

        val hidden = service.update(caller, UpdateWatchPath(added.id, "/videos/a", TemplateId(1), recursive = false, includeHidden = true)).orFail()

        assertEquals(true to true, hidden.recursive to hidden.includeHidden)
    }

    /** DEC Q156: update checks like add; an entry may keep its own directory, also in another case where case does not count. */
    @Test
    fun updateRefusesWhatAddRefusesAndKeepsTheEntry() {
        val a = service.add(caller, AddWatchPath(accountA, "/videos/a", TemplateId(1))).orFail()
        service.add(caller, AddWatchPath(accountA, "/videos/b", TemplateId(1))).orFail()
        val windows = WatchPathService(InMemoryWatchPathRepository(), events, PathRules.WINDOWS, templates)
        val own = windows.add(caller, AddWatchPath(accountA, "C:\\Videos", TemplateId(1))).orFail()

        val results = listOf(
            service.update(caller, UpdateWatchPath(a.id, "videos", TemplateId(1))),
            service.update(caller, UpdateWatchPath(a.id, "/videos/b", TemplateId(1))),
            service.update(caller, UpdateWatchPath(a.id, "/videos/a", TemplateId(2))),
        )

        assertEquals(
            listOf(
                UseCaseResult.Failure(UseCaseError(ErrorCode.WATCH_PATH_INVALID)),
                UseCaseResult.Failure(UseCaseError(ErrorCode.WATCH_PATH_DUPLICATE, listOf("/videos/b"))),
                UseCaseResult.Failure(UseCaseError(ErrorCode.TEMPLATE_NOT_FOUND, listOf("2"))),
            ),
            results,
        )
        assertEquals(a, service.list(caller, accountA).orFail().first())
        assertEquals("c:\\videos", windows.update(caller, UpdateWatchPath(own.id, "c:\\videos", TemplateId(1))).orFail().directory)
    }

    /** DEC Q156: "move after upload" needs an absolute target; without moving, any target is kept. */
    @Test
    fun updateRefusesMovingWithoutAnAbsoluteTarget() {
        val a = service.add(caller, AddWatchPath(accountA, "/videos/a", TemplateId(1))).orFail()
        fun move(on: Boolean, target: String?) =
            service.update(caller, UpdateWatchPath(a.id, "/videos/a", TemplateId(1), moveAfterUpload = on, moveTarget = target))

        val refused = listOf(null, " ", "done").map { move(true, it) }
        val kept = move(false, "done").orFail()

        assertEquals(List(3) { UseCaseResult.Failure(UseCaseError(ErrorCode.MOVE_TARGET_MISSING)) }, refused)
        assertEquals(false to "done", kept.moveAfterUpload to kept.moveTarget)
    }

    /** DEC Q155: remove deletes one directory and announces it; an unknown id is not found. */
    @Test
    fun removeDeletesADirectoryAndAnnouncesIt() {
        val a = service.add(caller, AddWatchPath(accountA, "/videos/a", TemplateId(1))).orFail()
        val b = service.add(caller, AddWatchPath(accountA, "/videos/b", TemplateId(1))).orFail()
        val received = mutableListOf<Event>()
        events.subscribe(caller) { received += it }

        service.remove(caller, a.id).orFail()

        assertEquals(listOf(b), service.list(caller, accountA).orFail())
        assertEquals(
            listOf("WATCH_PATH_REMOVED watchPath:${a.id.value} ${accountA.value} /videos/a"),
            received.map { "${it.type} ${it.entityId} ${it.accountId?.value} ${it.data["directory"]}" },
        )
        assertEquals(UseCaseResult.Failure(UseCaseError(ErrorCode.WATCH_PATH_NOT_FOUND, listOf("${a.id.value}"))), service.remove(caller, a.id))
    }

    /** DEC Q155: removeAll deletes the account's directories only, with one event each, and gives their number. */
    @Test
    fun removeAllDeletesTheDirectoriesOfTheAccountOnly() {
        val a = service.add(caller, AddWatchPath(accountA, "/videos/a", TemplateId(1))).orFail()
        val c = service.add(caller, AddWatchPath(accountA, "/videos/c", TemplateId(1))).orFail()
        val ofB = service.add(caller, AddWatchPath(accountB, "/videos/b", TemplateId(2))).orFail()
        val received = mutableListOf<Event>()
        events.subscribe(caller) { received += it }

        assertEquals(2, service.removeAll(caller, accountA).orFail())

        assertEquals(emptyList(), service.list(caller, accountA).orFail())
        assertEquals(listOf(ofB), service.list(caller, accountB).orFail())
        assertEquals(listOf("watchPath:${a.id.value}", "watchPath:${c.id.value}"), received.map { it.entityId })
        assertEquals(0, service.removeAll(caller, accountA).orFail())
    }

    /** DEC Q157: a directory changes places with its neighbour of the same account; both are announced; ends refuse. */
    @Test
    fun moveSwapsADirectoryWithItsNeighbourOfTheSameAccount() {
        val first = service.add(caller, AddWatchPath(accountA, "/videos/1", TemplateId(1))).orFail()
        service.add(caller, AddWatchPath(accountB, "/videos/b", TemplateId(2))).orFail()
        val second = service.add(caller, AddWatchPath(accountA, "/videos/2", TemplateId(1))).orFail()
        val received = mutableListOf<Event>()
        events.subscribe(caller) { received += it }

        service.move(caller, MoveWatchPath(second.id, MoveDirection.UP)).orFail()

        assertEquals(listOf(second, first), service.list(caller, accountA).orFail())
        assertEquals(
            setOf("WATCH_PATH_CHANGED watchPath:${first.id.value}", "WATCH_PATH_CHANGED watchPath:${second.id.value}"),
            received.map { "${it.type} ${it.entityId}" }.toSet(),
        )
        assertEquals(
            listOf(
                UseCaseResult.Failure(UseCaseError(ErrorCode.WATCH_PATH_AT_START)),
                UseCaseResult.Failure(UseCaseError(ErrorCode.WATCH_PATH_AT_END)),
                UseCaseResult.Failure(UseCaseError(ErrorCode.WATCH_PATH_NOT_FOUND, listOf("99"))),
            ),
            listOf(
                service.move(caller, MoveWatchPath(second.id, MoveDirection.UP)),
                service.move(caller, MoveWatchPath(first.id, MoveDirection.DOWN)),
                service.move(caller, MoveWatchPath(WatchPathId(99), MoveDirection.DOWN)),
            ),
        )
    }

    /** DEC Q155, Q157: changing directories needs CHANGE_CONFIGURATION; a reading caller is refused and nothing changes. */
    @Test
    fun aReadingCallerCannotChangeDirectories() {
        val added = service.add(caller, AddWatchPath(accountA, "/videos/a", TemplateId(1))).orFail()
        val port = PermissionEnforcement.protect(WatchPathPort::class.java, service)
        val reader = CallerContext(CallerKind.WEB_CLIENT, setOf(Permission.READ))

        val results = listOf(
            port.update(reader, UpdateWatchPath(added.id, "/videos/b", TemplateId(1))),
            port.move(reader, MoveWatchPath(added.id, MoveDirection.UP)),
            port.remove(reader, added.id),
            port.removeAll(reader, accountA),
        )

        assertEquals(List(4) { UseCaseResult.Failure(UseCaseError(ErrorCode.PERMISSION_DENIED, listOf("CHANGE_CONFIGURATION"))) }, results)
        assertEquals(listOf(added), port.list(reader, accountA).orFail())
    }

    /** DEC Q159: the view shows the last detected file and its time. */
    @Test
    fun theViewShowsTheLastDetectedFile() {
        val added = service.add(caller, AddWatchPath(accountA, "/videos/a", TemplateId(1))).orFail()
        repository.saveLastDetected(added.id, DetectedFile("/videos/a/folge-1.mp4", Instant.parse("2026-12-17T10:15:30Z")))

        val listed = service.list(caller, accountA).orFail().single()

        assertEquals("/videos/a/folge-1.mp4" to Instant.parse("2026-12-17T10:15:30Z"), listed.lastDetectedFile to listed.lastDetectedAt)
        assertEquals(null to null, added.lastDetectedFile to added.lastDetectedAt)
    }
}
