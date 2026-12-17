package ink.stroh.stfuok.adapter.filesystem

import ink.stroh.stfuok.core.application.ArchiveService
import ink.stroh.stfuok.core.application.AutoUploaderService
import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.domain.AutoUploaderRun
import ink.stroh.stfuok.core.domain.DirectoryMode
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.QueueFilter
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.domain.WatchPathId
import ink.stroh.stfuok.testkit.FakeDirectoryChangeSource
import ink.stroh.stfuok.testkit.FakeTransactions
import ink.stroh.stfuok.testkit.InMemoryArchiveRepository
import ink.stroh.stfuok.testkit.InMemoryQueueRepository
import ink.stroh.stfuok.testkit.InMemoryAutoUploaderSettingsRepository
import ink.stroh.stfuok.testkit.InMemoryTemplateRepository
import ink.stroh.stfuok.testkit.InMemoryWatchPathRepository
import ink.stroh.stfuok.testkit.ManualScheduler
import ink.stroh.stfuok.testkit.MutableClock
import ink.stroh.stfuok.testkit.TestAccounts
import ink.stroh.stfuok.testkit.testVideoQueuing
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.nio.file.attribute.FileTime
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The core's polling (DEC Q31, Q113) on real temporary directories through [NioFileSystem] (spec/07 Tests,
 * Adapters): native watching is refused, so every directory is polled. Time is the test's clock: files get their
 * modification time from it, and nothing sleeps. Defaults: polling every 10 s, stability period 5 s.
 */
class PollingOnRealDirectoriesIT {

    @TempDir
    lateinit var root: Path

    private val clock = MutableClock(Instant.now().truncatedTo(ChronoUnit.SECONDS))
    private val scheduler = ManualScheduler(clock)
    private val source = FakeDirectoryChangeSource()
    private val queue = InMemoryQueueRepository()
    private val events = EventBus(clock)
    private val rules = if (System.getProperty("os.name").lowercase().startsWith("windows")) PathRules.WINDOWS else PathRules.LINUX
    private val service by lazy {
        val archive = InMemoryArchiveRepository()
        AutoUploaderService(
            NioFileSystem(), queue, archive, InMemoryTemplateRepository(), events, rules, InMemoryWatchPathRepository(),
            ArchiveService(queue, archive, events, clock, FakeTransactions(), testVideoQueuing(queue, events)),
            scheduler, clock, source, testVideoQueuing(queue, events), InMemoryAutoUploaderSettingsRepository(),
        )
    }

    private fun queued() = queue.query(QueueFilter(), PageRequest(0, 1000)).items.map { Path.of(it.videoFile).fileName.toString() }

    /** A polled directory below the temporary root; its native watching is refused. */
    private fun polled(name: String): Path = Files.createDirectory(root.resolve(name)).also { source.refuse(it.toString(), "test: no native watching") }

    private fun start(directory: Path) =
        service.start(AutoUploaderRun(listOf(WatchPath.newWithDefaults(TestAccounts.A.id, directory.toString(), TemplateId(1)).copy(id = WatchPathId(1)))))

    /** Writes [bytes] more to [file], stamped with the test clock's time. */
    private fun append(file: Path, bytes: Int) {
        Files.write(file, ByteArray(bytes), StandardOpenOption.CREATE, StandardOpenOption.APPEND)
        Files.setLastModifiedTime(file, FileTime.from(clock.instant()))
    }

    /** A copy writes a piece every 2 s for 24 s, across two polls; only then the file stays unchanged. */
    @Test
    fun aLargeFileCopiedInPiecesIsQueuedOnceWhenItStopsGrowing() {
        val videos = polled("videos")
        start(videos)
        val file = videos.resolve("big.mp4")

        repeat(12) {
            append(file, MIB_4)
            scheduler.advance(Duration.ofSeconds(2))
        }
        val whileCopying = queued()
        scheduler.advance(Duration.ofSeconds(30))

        assertEquals(listOf(emptyList(), listOf("big.mp4")), listOf(whileCopying, queued()))
    }

    @Test
    fun manyFilesArrivingAtOnceAreEachQueuedOnce() {
        val videos = polled("videos")
        start(videos)

        val names = (1..300).map { "clip$it.mp4" }
        names.forEach { append(videos.resolve(it), 1) }
        scheduler.advance(Duration.ofSeconds(60))

        assertEquals(names.sorted(), queued().sorted())
    }

    /** spec/07 Fallback, DEC Q31d: deleted, the directory is unavailable; back, it is polled again and its files queued. */
    @Test
    fun aDeletedDirectoryIsUnavailableAndPolledAgainWhenItReturns() {
        val videos = polled("videos")
        start(videos)

        Files.delete(videos)
        scheduler.advance(Duration.ofSeconds(10))
        val whileGone = service.directoryModes()
        Files.createDirectory(videos)
        append(videos.resolve("later.mp4"), 1)
        scheduler.advance(Duration.ofSeconds(30))

        assertEquals(mapOf(WatchPathId(1) to DirectoryMode.UNAVAILABLE), whileGone)
        assertEquals(mapOf(WatchPathId(1) to DirectoryMode.POLLING), service.directoryModes())
        assertEquals(listOf("later.mp4"), queued())
    }

    @Test
    fun aRenamedDirectoryIsUnavailable() {
        val videos = polled("videos")
        start(videos)

        Files.move(videos, root.resolve("renamed"))
        scheduler.advance(Duration.ofSeconds(10))

        assertEquals(mapOf(WatchPathId(1) to DirectoryMode.UNAVAILABLE), service.directoryModes())
    }

    private companion object {
        const val MIB_4 = 4 * 1024 * 1024
    }
}
