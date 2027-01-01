package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.ArchiveService
import ink.stroh.stfuok.core.application.AutoUploaderService
import ink.stroh.stfuok.core.application.EventBus
import ink.stroh.stfuok.core.domain.AutoUploaderRun
import ink.stroh.stfuok.core.domain.AutoUploaderSettings
import ink.stroh.stfuok.core.domain.DirectoryMode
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

/** spec/07 Safety rescan and DEC Q31: natively watched directories are scanned again from time to time. */
class SafetyRescanTest {

    private val fs = InMemoryFileSystem()
    private val queue = InMemoryQueueRepository()
    private val archive = InMemoryArchiveRepository()
    private val clock = MutableClock()
    private val events = EventBus(clock)
    private val scheduler = ManualScheduler(clock)
    private val source = FakeDirectoryChangeSource()
    private val service = service(AutoUploaderSettings())

    @Test
    fun aNativeDirectoryIsRescannedAfterTheIntervalAndThenEveryInterval() {
        fs.directory("/native")
        service.start(run(directory(1, "/native")))
        fs.file("/native/a.mp4")

        scheduler.advance(Duration.ofMinutes(10).minusSeconds(1))
        val early = queued()
        scheduler.advance(Duration.ofSeconds(1))
        fs.file("/native/b.mp4")
        scheduler.advance(Duration.ofMinutes(10))

        assertEquals(listOf(emptyList(), listOf("/native/a.mp4", "/native/b.mp4")), listOf(early, queued()))
    }

    @Test
    fun noRescanRunsWhenItIsTurnedOff() {
        fs.directory("/native")
        service(AutoUploaderSettings(safetyRescanInterval = null)).start(run(directory(1, "/native")))
        fs.file("/native/a.mp4")

        scheduler.advance(Duration.ofHours(2))

        assertEquals(emptyList(), queued())
        assertEquals(0, scheduler.pendingTasks)
    }

    /** DEC Q31d: an unavailable directory is not rescanned; back in native mode it is scanned at once and rescanned again. */
    @Test
    fun aDirectoryIsRescannedOnlyWhileNativeAndAgainAfterItsReturn() {
        fs.directory("/native")
        service.start(run(directory(1, "/native")))
        scheduler.advance(Duration.ofMinutes(1))
        fs.delete("/native")
        source.unavailable("/native")
        fs.directory("/native")
        fs.listings.clear()

        scheduler.advance(Duration.ofMinutes(10))
        val returnScanOnly = fs.listings.toList()
        scheduler.advance(Duration.ofSeconds(10))

        assertEquals(listOf(listOf("/native"), listOf("/native", "/native")), listOf(returnScanOnly, fs.listings))
    }

    /** Polling scans already; a polled directory gets its polls and nothing more. */
    @Test
    fun aPolledDirectoryGetsNoRescanOnTopOfItsPolls() {
        fs.directory("/share")
        source.refuse("/share", "network share")
        service.start(run(directory(1, "/share")))
        fs.listings.clear()

        scheduler.advance(Duration.ofMinutes(10))

        assertEquals(60, fs.listings.size)
    }

    @Test
    fun anOverflowRescansTheDirectoryAtOnce() {
        fs.directory("/native")
        fs.directory("/other")
        service.start(run(directory(1, "/native"), directory(2, "/other")))
        fs.file("/native/lost.mp4")
        fs.listings.clear()

        source.overflow("/native")

        assertEquals(listOf("/native"), fs.listings)
        assertEquals(listOf("/native/lost.mp4"), queued())
    }

    /** DEC Q31f: directory i of n is first rescanned at interval * (1 + i/n). */
    @Test
    fun theRescansOfSeveralDirectoriesAreStaggered() {
        listOf("/a", "/b").forEach { fs.directory(it) }
        service.start(run(directory(1, "/a"), directory(2, "/b")))
        val start = clock.instant()
        val scans = mutableListOf<String>()
        fs.onList = { scans += "$it ${Duration.between(start, clock.instant()).toMinutes()}" }

        scheduler.advance(Duration.ofMinutes(26))

        assertEquals(listOf("/a 10", "/b 15", "/a 20", "/b 25"), scans)
    }

    /** DEC Q31f: requests during a scan of the same directory become one follow-up scan, never a second scan at the same time. */
    @Test
    fun requestsDuringAScanBecomeOneFollowUpScan() {
        fs.directory("/native")
        service.start(run(directory(1, "/native")))
        fs.listings.clear()
        var first = true
        fs.onList = {
            if (first) {
                first = false
                source.overflow("/native")
                source.overflow("/native")
            }
        }

        source.overflow("/native")

        assertEquals(listOf("/native", "/native"), fs.listings)
    }

    /** spec/07: a file no event reported is found by the rescan, counted as a miss and queued once when ready. */
    @Test
    fun aRescanCountsAndQueuesAFileNoEventReportedButNotOneThatWaits() {
        fs.directory("/native")
        fs.directory("/other")
        service.start(run(directory(1, "/native"), directory(2, "/other")))
        scheduler.advance(Duration.ofMinutes(10).minusSeconds(2))
        fs.file("/native/reported.mp4", lastModified = clock.instant())
        source.send("/native", FileChange.Created("/native/reported.mp4"))
        fs.file("/native/missed.mp4", lastModified = clock.instant())

        scheduler.advance(Duration.ofSeconds(2))
        val misses = service.missCounts()
        scheduler.advance(Duration.ofSeconds(5))

        assertEquals(mapOf(WatchPathId(1) to 1), misses)
        assertEquals(listOf("/native/reported.mp4", "/native/missed.mp4"), queued())
    }

    /** DEC Q16: the third miss within the window switches the directory to polling. */
    @Test
    fun repeatedMissesSwitchTheDirectoryToPolling() {
        fs.directory("/native")
        service.start(run(directory(1, "/native")))

        val modes = (1..3).map {
            fs.file("/native/missed$it.mp4")
            scheduler.advance(Duration.ofMinutes(10))
            service.directoryModes()[WatchPathId(1)]
        }

        assertEquals(listOf(DirectoryMode.NATIVE, DirectoryMode.NATIVE, DirectoryMode.POLLING), modes)
        assertEquals(emptySet(), source.watched)
    }

    /** DEC Q16: only misses within the window count; after the switch the directory is polled. */
    @Test
    fun onlyMissesWithinTheWindowSwitchAndThenTheDirectoryIsPolled() {
        fs.directory("/native")
        service.start(run(directory(1, "/native")))

        val modes = (1..9).map {
            if (it in setOf(1, 4, 8, 9)) fs.file("/native/missed$it.mp4")
            scheduler.advance(Duration.ofMinutes(10))
            service.directoryModes()[WatchPathId(1)]
        }
        fs.file("/native/later.mp4")
        scheduler.advance(Duration.ofSeconds(10))

        assertEquals(List(8) { DirectoryMode.NATIVE } + DirectoryMode.POLLING, modes)
        assertEquals("/native/later.mp4", queued().last())
    }

    /** spec/07 Lifecycle: a rescan running when the routine stops ends without queueing or scheduling anything. */
    @Test
    fun aRescanThatIsRunningWhenTheRoutineStopsEndsCleanly() {
        fs.directory("/native")
        service.start(run(directory(1, "/native")))
        fs.file("/native/old.mp4")
        fs.file("/native/new.mp4", lastModified = clock.instant().plus(Duration.ofMinutes(10)))
        fs.onList = { service.stop() }

        scheduler.advance(Duration.ofMinutes(10))

        assertEquals(emptyList(), queued())
        assertEquals(0, scheduler.pendingTasks)
    }

    @Test
    fun aDirectoryThatDisappearsDuringARescanBecomesUnavailable() {
        fs.directory("/native")
        service.start(run(directory(1, "/native")))
        fs.onList = { fs.delete("/native") }

        scheduler.advance(Duration.ofMinutes(10))

        assertEquals(DirectoryMode.UNAVAILABLE, service.directoryModes()[WatchPathId(1)])
    }

    @Test
    fun aDirectoryThatVanishesWhileTheRoutineStopsLeavesNothingBehind() {
        fs.directory("/native")
        service.start(run(directory(1, "/native")))
        fs.onList = {
            service.stop()
            fs.delete("/native")
        }

        scheduler.advance(Duration.ofMinutes(10))

        assertEquals(listOf<Any>(emptyMap<WatchPathId, DirectoryMode>(), 0), listOf(service.directoryModes(), scheduler.pendingTasks))
    }

    @Test
    fun aResumeFromSleepRescansEveryNativeDirectory() {
        listOf("/a", "/b", "/share").forEach { fs.directory(it) }
        source.refuse("/share", "network share")
        service.start(run(directory(1, "/a"), directory(2, "/b"), directory(3, "/share")))
        fs.listings.clear()

        service.systemResumed()

        assertEquals(listOf("/a", "/b"), fs.listings)
    }

    /** DEC Q32 (b): files an overflow rescan finds are counted for diagnostics but never switch to polling. */
    @Test
    fun overflowRescansCountMissesButDoNotSwitchToPolling() {
        fs.directory("/native")
        service.start(run(directory(1, "/native")))

        (1..3).forEach {
            fs.file("/native/lost$it.mp4")
            source.overflow("/native")
        }

        assertEquals(mapOf(WatchPathId(1) to 3), service.missCounts())
        assertEquals(DirectoryMode.NATIVE, service.directoryModes()[WatchPathId(1)])
        assertEquals(setOf("/native"), source.watched)
    }

    private fun service(settings: AutoUploaderSettings) = AutoUploaderService(
        fs, queue, archive, InMemoryTemplateRepository(), events, PathRules.LINUX, InMemoryWatchPathRepository(),
        ArchiveService(queue, archive, events, clock, FakeTransactions(), testVideoQueuing(queue, events)), scheduler, clock, source, testVideoQueuing(queue, events), InMemoryAutoUploaderSettingsRepository(settings),
    )

    private fun queued() = queue.query(QueueFilter(), PageRequest(0, 100)).items.map { it.videoFile }

    private fun run(vararg directories: WatchPath) = AutoUploaderRun(directories.toList())

    private fun directory(id: Long, path: String) = WatchPath.newWithDefaults(TestAccounts.A.id, path, TemplateId(1)).copy(id = WatchPathId(id))
}
