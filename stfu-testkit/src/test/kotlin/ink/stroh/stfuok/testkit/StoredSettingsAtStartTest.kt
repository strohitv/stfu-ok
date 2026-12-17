package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.ArchiveService
import ink.stroh.stfuok.core.application.AutoUploaderService
import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.domain.AutoUploaderRun
import ink.stroh.stfuok.core.domain.AutoUploaderSettings
import ink.stroh.stfuok.core.domain.FileChange
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.QueueFilter
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.domain.WatchPathId
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q149, P4: the AutoUploader reads the stored settings each time a run starts. */
class StoredSettingsAtStartTest {

    private val fs = InMemoryFileSystem()
    private val queue = InMemoryQueueRepository()
    private val archive = InMemoryArchiveRepository()
    private val clock = MutableClock()
    private val events = EventBus(clock)
    private val scheduler = ManualScheduler(clock)
    private val source = FakeDirectoryChangeSource()
    private val settings = InMemoryAutoUploaderSettingsRepository(AutoUploaderSettings(safetyRescanInterval = null))
    private val service = AutoUploaderService(
        fs, queue, archive, InMemoryTemplateRepository(), events, PathRules.LINUX, InMemoryWatchPathRepository(),
        ArchiveService(queue, archive, events, clock, FakeTransactions(), testVideoQueuing(queue, events)), scheduler, clock, source,
        testVideoQueuing(queue, events), settings,
    )

    @Test
    fun aRunStartedAfterASavePollsWithTheNewInterval() {
        settings.save(settings.load().copy(pollingInterval = Duration.ofSeconds(30)))
        fs.directory("/share")
        source.refuse("/share", "network share")
        service.start(run(directory(1, "/share")))
        fs.file("/share/a.mp4")

        scheduler.advance(Duration.ofSeconds(29))
        val early = queued()
        scheduler.advance(Duration.ofSeconds(1 + 5))

        assertEquals(listOf(emptyList(), listOf("/share/a.mp4")), listOf(early, queued()))
    }

    @Test
    fun aRunStartedAfterASaveUsesTheNewStabilityPeriodAndIgnoreList() {
        settings.save(settings.load().copy(stabilityPeriod = Duration.ofSeconds(20), ignoredFiles = "*.skip.mp4"))
        fs.directory("/native")
        fs.file("/native/old.skip.mp4")
        service.start(run(directory(1, "/native")))
        fs.file("/native/new.mp4", lastModified = clock.instant())

        source.send("/native", FileChange.Created("/native/new.mp4"))
        scheduler.advance(Duration.ofSeconds(19))
        val early = queued()
        scheduler.advance(Duration.ofSeconds(1))

        assertEquals(listOf(emptyList(), listOf("/native/new.mp4")), listOf(early, queued()))
    }

    @Test
    fun aRunStartedAfterASaveUsesTheNewSafetyRescanInterval() {
        settings.save(settings.load().copy(safetyRescanInterval = Duration.ofMinutes(2)))
        fs.directory("/native")
        service.start(run(directory(1, "/native")))
        fs.file("/native/missed.mp4")

        scheduler.advance(Duration.ofMinutes(2).minusSeconds(1))
        val early = queued()
        scheduler.advance(Duration.ofSeconds(1))

        assertEquals(listOf(emptyList(), listOf("/native/missed.mp4")), listOf(early, queued()))
    }

    @Test
    fun aRunStartedAfterSwitchingTheSafetyRescanOffDoesNotRescan() {
        settings.save(settings.load().copy(safetyRescanInterval = null))
        fs.directory("/native")
        service.start(run(directory(1, "/native")))
        fs.file("/native/missed.mp4")

        scheduler.advance(Duration.ofHours(2))

        assertEquals(emptyList(), queued())
    }

    @Test
    fun aSaveDuringARunCountsFromTheNextStart() {
        fs.directory("/share")
        source.refuse("/share", "network share")
        service.start(run(directory(1, "/share")))
        settings.save(settings.load().copy(pollingInterval = Duration.ofSeconds(30)))
        fs.file("/share/a.mp4")
        scheduler.advance(Duration.ofSeconds(10))
        val running = queued()

        service.stop()
        service.start(run(directory(1, "/share")))
        fs.file("/share/b.mp4")
        scheduler.advance(Duration.ofSeconds(29))
        val early = queued()
        scheduler.advance(Duration.ofSeconds(1))

        assertEquals(
            listOf(listOf("/share/a.mp4"), listOf("/share/a.mp4"), listOf("/share/a.mp4", "/share/b.mp4")),
            listOf(running, early, queued()),
        )
    }

    private fun queued() = queue.query(QueueFilter(), PageRequest(0, 100)).items.map { it.videoFile }

    private fun run(vararg directories: WatchPath) = AutoUploaderRun(directories.toList())

    private fun directory(id: Long, path: String) = WatchPath.newWithDefaults(TestAccounts.A.id, path, TemplateId(1)).copy(id = WatchPathId(id))
}
