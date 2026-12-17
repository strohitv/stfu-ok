package ink.stroh.stfuok.adapter.filesystem.watch

import ink.stroh.stfuok.adapter.filesystem.NioFileSystem
import ink.stroh.stfuok.core.application.ArchiveService
import ink.stroh.stfuok.core.application.AutoUploaderService
import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.domain.AutoUploaderRun
import ink.stroh.stfuok.core.domain.DirectoryMode
import ink.stroh.stfuok.core.domain.FileChange
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.QueueFilter
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPath
import ink.stroh.stfuok.core.domain.WatchPathId
import ink.stroh.stfuok.core.port.outbound.DirectoryChangeSource
import ink.stroh.stfuok.core.port.outbound.DirectoryListener
import ink.stroh.stfuok.core.port.outbound.WatchRegistration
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
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.nio.file.attribute.FileTime
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.fail

/**
 * The safety rescan end to end (spec/07 Tests, plan E10): the AutoUploader on real temporary directories with the
 * native source of this OS, behind a wrapper that drops file changes on request. The core runs on the test thread:
 * the native source hands its calls to [pending], the test runs them. Time is the test's clock; only the native
 * events are awaited in real time. Defaults: stability 5 s, polling 10 s, safety rescan every 10 min, polling after 3
 * misses within 60 min.
 */
class NativeSafetyRescanIT {

    @TempDir
    lateinit var tempDir: Path

    private val root by lazy { tempDir.toRealPath() }
    private val clock = MutableClock(Instant.now().truncatedTo(ChronoUnit.SECONDS))
    private val scheduler = ManualScheduler(clock)
    private val queue = InMemoryQueueRepository()
    private val pending = LinkedBlockingQueue<Runnable>()
    private val native = NativeDirectoryChangeSource.forOs(System.getProperty("os.name"), pending::add)
    private val source = DroppingSource(native)
    private val rules = if (System.getProperty("os.name").lowercase().startsWith("windows")) PathRules.WINDOWS else PathRules.LINUX
    private val service by lazy {
        val archive = InMemoryArchiveRepository()
        val events = EventBus(clock)
        AutoUploaderService(
            NioFileSystem(), queue, archive, InMemoryTemplateRepository(), events, rules, InMemoryWatchPathRepository(),
            ArchiveService(queue, archive, events, clock, FakeTransactions(), testVideoQueuing(queue, events)),
            scheduler, clock, source, testVideoQueuing(queue, events), InMemoryAutoUploaderSettingsRepository(),
        )
    }

    @AfterEach
    fun closeSource() = native.close()

    /** Passes the native signals on, or drops the file changes while [dropping]; records both. */
    private class DroppingSource(private val native: DirectoryChangeSource) : DirectoryChangeSource {
        var dropping = false
        val passed = mutableListOf<String>()
        val dropped = mutableListOf<String>()
        var cancels = 0

        override fun watch(directory: String, recursive: Boolean, listener: DirectoryListener): WatchRegistration {
            val wrapped = object : DirectoryListener {
                override fun changed(change: FileChange) {
                    if (dropping) dropped += change.toString() else passed += change.toString().also { listener.changed(change) }
                }

                override fun overflow() = listener.overflow()

                override fun unavailable(reason: String) {
                    passed += "unavailable"
                    listener.unavailable(reason)
                }
            }
            return when (val registration = native.watch(directory, recursive, wrapped)) {
                is WatchRegistration.Active -> WatchRegistration.Active { cancels++; registration.subscription.cancel() }
                is WatchRegistration.Failed -> registration
            }
        }
    }

    private fun queued() = queue.query(QueueFilter(), PageRequest(0, 1000)).items.map { Path.of(it.videoFile).fileName.toString() }

    private fun mode() = service.directoryModes()[WatchPathId(1)]

    private fun start(directory: Path) =
        service.start(AutoUploaderRun(listOf(WatchPath.newWithDefaults(TestAccounts.A.id, directory.toString(), TemplateId(1)).copy(id = WatchPathId(1)))))

    /** Writes a byte to [file], stamped with the test clock's time. */
    private fun append(file: Path) {
        Files.write(file, ByteArray(1), StandardOpenOption.CREATE, StandardOpenOption.APPEND)
        Files.setLastModifiedTime(file, FileTime.from(clock.instant()))
    }

    /** Runs the core's share of the native signals until one in [signals] [matches]; up to 10 s. */
    private fun await(signals: List<String>, description: String, matches: (String) -> Boolean) {
        val end = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        while (signals.none(matches)) {
            val left = end - System.nanoTime()
            if (left <= 0) fail("no signal: $description; passed ${source.passed}, dropped ${source.dropped}")
            pending.poll(minOf(left, TimeUnit.MILLISECONDS.toNanos(50)), TimeUnit.NANOSECONDS)?.run()
        }
        generateSequence { pending.poll() }.forEach { it.run() }
    }

    private fun mentions(name: String) = { signal: String -> signal.contains(name) }

    @Test
    fun aNativeEventQueuesTheFileAfterTheStabilityPeriodWithoutARescan() {
        val videos = Files.createDirectory(root.resolve("videos"))
        start(videos)

        append(videos.resolve("a.mp4"))
        await(source.passed, "a.mp4", mentions("a.mp4"))
        scheduler.advance(Duration.ofSeconds(5))

        assertEquals(DirectoryMode.NATIVE, mode())
        assertEquals(listOf("a.mp4"), queued())
        assertEquals(emptyMap(), service.missCounts().filterValues { it > 0 })
    }

    @Test
    fun aFileWhoseEventsWereDroppedIsQueuedByTheSafetyRescan() {
        val videos = Files.createDirectory(root.resolve("videos"))
        start(videos)
        source.dropping = true

        append(videos.resolve("a.mp4"))
        await(source.dropped, "a.mp4 dropped", mentions("a.mp4"))
        scheduler.advance(Duration.ofMinutes(9))
        val beforeRescan = queued()
        scheduler.advance(Duration.ofMinutes(1))

        assertEquals(listOf(emptyList(), listOf("a.mp4")), listOf(beforeRescan, queued()))
        assertEquals(mapOf(WatchPathId(1) to 1), service.missCounts())
        assertEquals(DirectoryMode.NATIVE, mode())
    }

    /** DEC Q16: the third miss within the window ends native watching; the directory is polled. */
    @Test
    fun threeMissesWithinTheWindowSwitchTheDirectoryToPolling() {
        val videos = Files.createDirectory(root.resolve("videos"))
        start(videos)
        source.dropping = true

        val modes = (1..3).map {
            append(videos.resolve("missed$it.mp4"))
            await(source.dropped, "missed$it.mp4 dropped", mentions("missed$it.mp4"))
            scheduler.advance(Duration.ofMinutes(10))
            mode()
        }
        append(videos.resolve("later.mp4"))
        scheduler.advance(Duration.ofSeconds(20))

        assertEquals(listOf(DirectoryMode.NATIVE, DirectoryMode.NATIVE, DirectoryMode.POLLING), modes)
        assertEquals(1, source.cancels)
        assertEquals(listOf("later.mp4", "missed1.mp4", "missed2.mp4", "missed3.mp4"), queued().sorted())
    }

    /** spec/07 Fallback, DEC Q31d: the native signal makes it unavailable; back, it is watched natively again. */
    @Test
    fun aDeletedDirectoryIsUnavailableAndWatchedNativelyWhenItReturns() {
        val videos = Files.createDirectory(root.resolve("videos"))
        start(videos)

        Files.delete(videos)
        await(source.passed, "unavailable") { it == "unavailable" }
        val whileGone = mode()
        Files.createDirectory(videos)
        scheduler.advance(Duration.ofSeconds(10))
        append(videos.resolve("later.mp4"))
        await(source.passed, "later.mp4", mentions("later.mp4"))
        scheduler.advance(Duration.ofSeconds(5))

        assertEquals(listOf(DirectoryMode.UNAVAILABLE, DirectoryMode.NATIVE), listOf(whileGone, mode()))
        assertEquals(listOf("later.mp4"), queued())
    }
}
