package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.ArchiveService
import ink.stroh.stfuok.core.application.AutoUploaderService
import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.application.PermissionEnforcement
import ink.stroh.stfuok.core.domain.AutoUploaderRun
import ink.stroh.stfuok.core.domain.DirectoryMode
import ink.stroh.stfuok.core.domain.FileChange
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.QueueFilter
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.domain.WatchPathId
import ink.stroh.stfuok.core.port.inbound.AutoUploaderPort
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CallerKind
import ink.stroh.stfuok.core.port.inbound.Event
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.Permission
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals

/** spec/07 Fallback and DEC Q31: each directory of a run is native, polled or unavailable. */
class DirectoryModesTest {

    private val fs = InMemoryFileSystem()
    private val queue = InMemoryQueueRepository()
    private val archive = InMemoryArchiveRepository()
    private val clock = MutableClock()
    private val events = EventBus(clock)
    private val scheduler = ManualScheduler(clock)
    private val source = FakeDirectoryChangeSource()
    private val service = AutoUploaderService(
        fs, queue, archive, InMemoryTemplateRepository(), events, PathRules.LINUX, InMemoryWatchPathRepository(),
        ArchiveService(queue, archive, events, clock, FakeTransactions(), testVideoQueuing(queue, events)), scheduler, clock, source, testVideoQueuing(queue, events),
        InMemoryAutoUploaderSettingsRepository(),
    )

    @Test
    fun eachDirectoryStartsNativePolledOrUnavailable() {
        fs.directory("/native")
        fs.directory("/share")
        source.refuse("/share", "network share")

        service.start(run(directory(1, "/native"), directory(2, "/share"), directory(3, "/unplugged")))

        assertEquals(
            mapOf(WatchPathId(1) to DirectoryMode.NATIVE, WatchPathId(2) to DirectoryMode.POLLING, WatchPathId(3) to DirectoryMode.UNAVAILABLE),
            service.directoryModes(),
        )
        assertEquals(setOf("/native"), source.watched)
    }

    @Test
    fun aNativeNotificationLeadsToTheReadinessCheck() {
        fs.directory("/native")
        service.start(run(directory(1, "/native")))
        fs.file("/native/new.mp4", lastModified = clock.instant())

        source.send("/native", FileChange.Created("/native/new.mp4"))
        scheduler.advance(Duration.ofSeconds(5))

        assertEquals(listOf("/native/new.mp4"), queued())
    }

    private fun queued() = queue.query(QueueFilter(), PageRequest(0, 100)).items.map { it.videoFile }

    @Test
    fun aPolledDirectoryIsScannedEveryPollingIntervalAndNotEarlier() {
        fs.directory("/share")
        source.refuse("/share", "network share")
        service.start(run(directory(1, "/share")))
        fs.file("/share/a.mp4")

        scheduler.advance(Duration.ofSeconds(9))
        val early = queued()
        scheduler.advance(Duration.ofSeconds(1))
        fs.file("/share/b.mp4")
        scheduler.advance(Duration.ofSeconds(10))

        assertEquals(listOf(emptyList(), listOf("/share/a.mp4", "/share/b.mp4")), listOf(early, queued()))
    }

    @Test
    fun aDirectoryThatGoesAwayBecomesUnavailableAndForgetsItsWaitingFiles() {
        fs.directory("/native")
        fs.directory("/other")
        service.start(run(directory(1, "/native"), directory(2, "/other")))
        listOf("/native/a.mp4", "/other/b.mp4").forEach {
            fs.file(it, lastModified = clock.instant())
            service.fileChanged(FileChange.Created(it))
        }

        source.unavailable("/native")
        scheduler.advance(Duration.ofSeconds(5))

        assertEquals(DirectoryMode.UNAVAILABLE, service.directoryModes()[WatchPathId(1)])
        assertEquals(setOf("/other"), source.watched)
        assertEquals(listOf("/other/b.mp4"), queued())
    }

    @Test
    fun aPolledDirectoryFoundMissingBecomesUnavailable() {
        fs.directory("/share")
        source.refuse("/share", "network share")
        service.start(run(directory(1, "/share")))

        fs.delete("/share")
        scheduler.advance(Duration.ofSeconds(10))

        assertEquals(DirectoryMode.UNAVAILABLE, service.directoryModes()[WatchPathId(1)])
    }

    /** DEC Q31d: probed every polling interval; when back, native is retried and the directory is scanned at once. */
    @Test
    fun anUnavailableDirectoryThatComesBackIsWatchedNativelyAndScanned() {
        service.start(run(directory(1, "/unplugged")))
        scheduler.advance(Duration.ofSeconds(10))
        val stillMissing = service.directoryModes()[WatchPathId(1)]

        fs.directory("/unplugged")
        fs.file("/unplugged/a.mp4")
        scheduler.advance(Duration.ofSeconds(10))

        assertEquals(listOf(DirectoryMode.UNAVAILABLE, DirectoryMode.NATIVE), listOf(stillMissing, service.directoryModes()[WatchPathId(1)]))
        assertEquals(setOf("/unplugged"), source.watched)
        assertEquals(listOf("/unplugged/a.mp4"), queued())
    }

    @Test
    fun aDirectoryThatComesBackButCannotBeWatchedIsPolled() {
        source.refuse("/unplugged", "network share")
        service.start(run(directory(1, "/unplugged")))
        fs.directory("/unplugged")
        scheduler.advance(Duration.ofSeconds(10))

        fs.file("/unplugged/a.mp4")
        scheduler.advance(Duration.ofSeconds(10))

        assertEquals(DirectoryMode.POLLING, service.directoryModes()[WatchPathId(1)])
        assertEquals(listOf("/unplugged/a.mp4"), queued())
    }

    /** DEC Q31d: no periodic retry of native watching while polling. */
    @Test
    fun aPolledDirectoryIsNotRegisteredAgainWhilePolling() {
        fs.directory("/share")
        source.refuse("/share", "network share")
        service.start(run(directory(1, "/share")))

        scheduler.advance(Duration.ofMinutes(5))

        assertEquals(mapOf("/share" to 1), source.registrations)
    }

    /** DEC Q31e: every mode change is announced (and logged), the first mode of a run included. */
    @Test
    fun everyModeChangeIsAnnounced() {
        fs.directory("/native")
        val received = mutableListOf<Event>()
        events.subscribe(CallerContext.LOCAL_DESKTOP) { received += it }
        service.start(run(directory(1, "/native"), directory(2, "/unplugged")))

        source.unavailable("/native")

        assertEquals(
            listOf("watchPath:1 NATIVE", "watchPath:2 UNAVAILABLE", "watchPath:1 UNAVAILABLE"),
            received.filter { it.type == EventType.DIRECTORY_MODE_CHANGED }.map { "${it.entityId} ${it.data["mode"]}" },
        )
    }

    @Test
    fun aReaderSeesTheModesThroughThePort() {
        val port = PermissionEnforcement.protect(AutoUploaderPort::class.java, service)
        val reader = CallerContext(CallerKind.WEB_CLIENT, setOf(Permission.READ))
        service.start(run(directory(1, "/unplugged")))

        assertEquals(mapOf(WatchPathId(1) to DirectoryMode.UNAVAILABLE), port.directoryModes(reader).orFail())
    }

    @Test
    fun stoppingEndsSubscriptionsPollsAndProbes() {
        fs.directory("/native")
        fs.directory("/share")
        source.refuse("/share", "network share")
        service.start(run(directory(1, "/native"), directory(2, "/share"), directory(3, "/unplugged")))

        service.stop()

        assertEquals(emptySet(), source.watched)
        assertEquals(0, scheduler.pendingTasks)
        assertEquals(emptyMap(), service.directoryModes())
    }

    private fun run(vararg directories: WatchPath) = AutoUploaderRun(directories.toList())

    private fun directory(id: Long, path: String) = WatchPath.newWithDefaults(TestAccounts.A.id, path, TemplateId(1)).copy(id = WatchPathId(id))
}
