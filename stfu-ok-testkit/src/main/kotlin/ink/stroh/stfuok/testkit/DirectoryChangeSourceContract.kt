package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.FileChange
import ink.stroh.stfuok.core.port.outbound.DirectoryChangeSource
import ink.stroh.stfuok.core.port.outbound.DirectoryListener
import ink.stroh.stfuok.core.port.outbound.WatchRegistration
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * What every real DirectoryChangeSource does on real temporary directories (spec/07 Tests, DEC Q31a, Q113); the
 * native adapters of E10 run it on every OS. Signals are recorded as text with paths relative to the root, for
 * example "created videos/a.mp4". Where systems differ the contract accepts each faithful form: a new file may
 * come as created or modified, a rename as moved or as deleted plus created.
 */
abstract class DirectoryChangeSourceContract {

    @TempDir
    lateinit var tempDir: Path

    /** The temporary root with links resolved (macOS reports /private/var for /var). */
    protected val root: Path by lazy { tempDir.toRealPath() }

    protected abstract fun createSource(): DirectoryChangeSource

    /** Lets the source report what happened on disk so far; native sources report by themselves. */
    protected open fun deliver() {}

    private val source by lazy { createSource() }
    private val registrations = mutableListOf<WatchRegistration.Active>()

    @AfterEach
    fun cancelWatches() = registrations.forEach { it.subscription.cancel() }

    /** Collects the signals of one watch; called from any thread. */
    protected inner class Recorder : DirectoryListener {
        val signals = LinkedBlockingQueue<String>()
        val seen = mutableListOf<String>()

        override fun changed(change: FileChange) {
            signals += when (change) {
                is FileChange.Created -> "created ${relative(change.path)}"
                is FileChange.Modified -> "modified ${relative(change.path)}"
                is FileChange.Deleted -> "deleted ${relative(change.path)}"
                is FileChange.Moved -> "moved ${relative(change.from)} -> ${relative(change.to)}"
            }
        }

        override fun overflow() {
            signals += "overflow"
        }

        override fun unavailable(reason: String) {
            signals += "unavailable"
        }

        /** Waits up to 10 s for a signal that [matches]; keeps every signal seen in [seen]. */
        fun await(description: String, matches: (String) -> Boolean): String {
            val end = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
            while (true) {
                deliver()
                val left = end - System.nanoTime()
                if (left <= 0) fail("no signal: $description; seen: $seen")
                val signal = signals.poll(minOf(left, TimeUnit.MILLISECONDS.toNanos(50)), TimeUnit.NANOSECONDS) ?: continue
                seen += signal
                if (matches(signal)) return signal
            }
        }

        /** Lets the source report once more and keeps every signal waiting in [seen]; gives [seen]. */
        fun drain(): List<String> {
            deliver()
            generateSequence { signals.poll() }.forEach { seen += it }
            return seen
        }
    }

    private fun relative(path: String) = root.relativize(Path.of(path)).toString().replace('\\', '/')

    protected fun directory(name: String): Path = Files.createDirectories(root.resolve(name))

    protected fun watch(directory: Path, recursive: Boolean = true): Recorder {
        val recorder = Recorder()
        val registration = source.watch(directory.toString(), recursive, recorder)
        if (registration !is WatchRegistration.Active) fail("watching $directory failed: $registration")
        registrations += registration
        return recorder
    }

    private fun write(file: Path, bytes: Int = 1) {
        Files.write(file, ByteArray(bytes), StandardOpenOption.CREATE, StandardOpenOption.APPEND)
    }

    private fun names(path: String) = { signal: String -> signal.endsWith(" $path") }

    @Test
    fun aNewFileIsReported() {
        val videos = directory("videos")
        val recorder = watch(videos)

        write(videos.resolve("a.mp4"))

        recorder.await("created videos/a.mp4") { it == "created videos/a.mp4" || it == "modified videos/a.mp4" }
    }

    @Test
    fun aGrowingFileIsReported() {
        val videos = directory("videos")
        write(videos.resolve("a.mp4"))
        val recorder = watch(videos)

        write(videos.resolve("a.mp4"), 1024)

        recorder.await("modified videos/a.mp4", names("videos/a.mp4"))
    }

    @Test
    fun aDeletedFileIsReported() {
        val videos = directory("videos")
        write(videos.resolve("a.mp4"))
        val recorder = watch(videos)

        Files.delete(videos.resolve("a.mp4"))

        recorder.await("deleted videos/a.mp4") { it == "deleted videos/a.mp4" || it.startsWith("moved videos/a.mp4 ->") }
    }

    @Test
    fun aRenamedFileIsReportedAtItsNewPath() {
        val videos = directory("videos")
        write(videos.resolve("a.part"))
        val recorder = watch(videos)

        Files.move(videos.resolve("a.part"), videos.resolve("a.mp4"))

        recorder.await("videos/a.mp4 as created or moved") { it == "created videos/a.mp4" || it == "moved videos/a.part -> videos/a.mp4" }
    }

    /** spec/07: recursive watching includes directories created after the watch started. */
    @Test
    fun aFileInANewSubdirectoryIsReportedWhenRecursive() {
        val videos = directory("videos")
        val recorder = watch(videos, recursive = true)

        val season = Files.createDirectories(videos.resolve("season1/part2"))
        write(season.resolve("e1.mp4"))

        recorder.await("videos/season1/part2/e1.mp4", names("videos/season1/part2/e1.mp4"))
    }

    @Test
    fun aFileInAnExistingSubdirectoryIsReportedWhenRecursive() {
        val videos = directory("videos")
        val season = directory("videos/season1/part2")
        val recorder = watch(videos, recursive = true)

        write(season.resolve("e1.mp4"))

        recorder.await("videos/season1/part2/e1.mp4", names("videos/season1/part2/e1.mp4"))
    }

    /** A renamed subdirectory is watched under its new name. */
    @Test
    fun aFileInARenamedSubdirectoryIsReportedAtItsNewPath() {
        val videos = directory("videos")
        directory("videos/season1")
        val recorder = watch(videos, recursive = true)

        Files.move(videos.resolve("season1"), videos.resolve("season2"))
        recorder.await("videos/season2", names("videos/season2"))
        write(videos.resolve("season2/e1.mp4"))

        recorder.await("videos/season2/e1.mp4", names("videos/season2/e1.mp4"))
    }

    /** Only the watched directory itself going away makes the source unavailable. */
    @Test
    fun aDeletedSubdirectoryKeepsTheWatch() {
        val videos = directory("videos")
        val season = directory("videos/season1")
        val recorder = watch(videos, recursive = true)

        Files.delete(season)
        recorder.await("deleted videos/season1") { it == "deleted videos/season1" }
        write(videos.resolve("marker.mp4"))

        recorder.await("videos/marker.mp4", names("videos/marker.mp4"))
        assertTrue("unavailable" !in recorder.drain(), "unavailable after a subdirectory was deleted: ${recorder.seen}")
    }

    /** Watch paths may be nested (QL13); each watch gets the changes below its own directory. */
    @Test
    fun nestedWatchesEachGetTheirChanges() {
        val videos = directory("videos")
        val season = directory("videos/season1")
        val outer = watch(videos, recursive = true)
        val inner = watch(season, recursive = false)

        write(season.resolve("e1.mp4"))
        write(videos.resolve("trailer.mp4"))

        outer.await("videos/season1/e1.mp4", names("videos/season1/e1.mp4"))
        outer.await("videos/trailer.mp4", names("videos/trailer.mp4"))
        inner.await("videos/season1/e1.mp4", names("videos/season1/e1.mp4"))
        assertTrue(inner.drain().none { it.endsWith("trailer.mp4") }, "the inner watch got the outer directory: ${inner.seen}")
    }

    /** Two watches on one directory are independent: cancelling one keeps the other. */
    @Test
    fun cancellingOneOfTwoWatchesOnADirectoryKeepsTheOther() {
        val videos = directory("videos")
        val cancelled = source.watch(videos.toString(), true, Recorder()) as WatchRegistration.Active
        val kept = watch(videos)

        cancelled.subscription.cancel()
        write(videos.resolve("a.mp4"))

        kept.await("videos/a.mp4", names("videos/a.mp4"))
    }

    @Test
    fun aSubdirectoryIsLeftOutWhenNotRecursive() {
        val videos = directory("videos")
        val season = directory("videos/season1")
        val recorder = watch(videos, recursive = false)

        write(season.resolve("e1.mp4"))
        write(videos.resolve("marker.mp4"))

        recorder.await("videos/marker.mp4", names("videos/marker.mp4"))
        val seen = recorder.drain()
        assertTrue(seen.none { it.contains("season1/e1.mp4") }, "reported from a subdirectory: $seen")
    }

    /** spec/07 Fallback: a deleted watched directory is reported as unavailable. */
    @Test
    fun aDeletedDirectoryIsUnavailable() {
        val videos = directory("videos")
        val recorder = watch(videos)

        Files.delete(videos)

        recorder.await("unavailable") { it == "unavailable" }
    }

    /** spec/07 Fallback: a renamed watched directory is reported as unavailable. */
    @Test
    fun aRenamedDirectoryIsUnavailable() {
        val videos = directory("videos")
        val recorder = watch(videos)

        Files.move(videos, root.resolve("renamed"))

        recorder.await("unavailable") { it == "unavailable" }
    }

    /** After cancel nothing more comes; a second watched directory shows that the events had time to arrive. */
    @Test
    fun aCancelledWatchReportsNothingMore() {
        val videos = directory("videos")
        val other = directory("other")
        val cancelled = Recorder()
        val registration = source.watch(videos.toString(), true, cancelled) as WatchRegistration.Active
        val marker = watch(other)

        registration.subscription.cancel()
        write(videos.resolve("a.mp4"))
        write(other.resolve("marker.mp4"))

        marker.await("other/marker.mp4", names("other/marker.mp4"))
        assertEquals(emptyList(), cancelled.drain())
    }

    /** spec/07 Tests: many files at once are each reported, or the source says it lost events (overflow). */
    @Test
    fun manyFilesAtOnceAreEachReportedOrOverflow() {
        val videos = directory("videos")
        val recorder = watch(videos)
        val missing = (1..500).map { "videos/clip$it.mp4" }.toMutableSet()

        missing.toList().forEach { write(root.resolve(it)) }

        recorder.await("all 500 files or overflow") { signal ->
            missing.removeIf { signal.endsWith(" $it") }
            signal == "overflow" || missing.isEmpty()
        }
    }

    /** The core checks that a directory exists first; a missing one still fails instead of throwing. */
    @Test
    fun aMissingDirectoryCannotBeWatched() {
        val registration = source.watch(root.resolve("missing").toString(), true, Recorder())

        assertTrue(registration is WatchRegistration.Failed, "watching a missing directory gave $registration")
    }
}
