package ink.stroh.stfuok.adapter.filesystem.watch

import ink.stroh.stfuok.core.domain.FileChange
import ink.stroh.stfuok.core.port.outbound.DirectoryListener
import ink.stroh.stfuok.core.port.outbound.WatchRegistration
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.io.TempDir
import java.io.IOException
import java.nio.file.FileSystems
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.WatchEvent
import java.nio.file.WatchKey
import java.nio.file.WatchService
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadFactory
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.fail

/** Threading, shutdown and registration errors of the WatchService source (DEC F4, F5, F6), on the OS's own service. */
class WatchServiceDirectoryChangeSourceIT {

    @TempDir
    lateinit var tempDir: Path

    private val root by lazy { tempDir.toRealPath() }
    private val windows = System.getProperty("os.name").lowercase().startsWith("windows")
    private val native = FileSystems.getDefault().newWatchService().use { it.javaClass.name }

    /** Holds the listener calls until [runAll] (the core's executor in the app). */
    private val pending = LinkedBlockingQueue<Runnable>()
    private val threads = mutableListOf<Thread>()
    private val threadFactory = ThreadFactory { task -> Thread(task, "stfu-watch-test").apply { isDaemon = true; threads += this } }
    private var failRegistration: IOException? = null

    /** Runs just before a directory is registered, to create what the race needs at that moment. */
    private var beforeRegister: (Path) -> Unit = {}
    private val sources = mutableListOf<WatchServiceDirectoryChangeSource>()

    private fun source(newService: () -> WatchService = { FileSystems.getDefault().newWatchService() }, fileTree: Boolean = windows) =
        WatchServiceDirectoryChangeSource(pending::add, fileTree, native, newService, ::register, threadFactory).also { sources += it }

    private fun register(directory: Path, service: WatchService, tree: Boolean): WatchKey {
        failRegistration?.let { throw it }
        beforeRegister(directory)
        val kinds = arrayOf<WatchEvent.Kind<*>>(
            java.nio.file.StandardWatchEventKinds.ENTRY_CREATE, java.nio.file.StandardWatchEventKinds.ENTRY_DELETE,
            java.nio.file.StandardWatchEventKinds.ENTRY_MODIFY,
        )
        return if (tree) directory.register(service, kinds, com.sun.nio.file.ExtendedWatchEventModifier.FILE_TREE) else directory.register(service, *kinds)
    }

    @AfterEach
    fun closeSources() = sources.forEach { it.close() }

    private class Recorder : DirectoryListener {
        val signals = mutableListOf<String>()
        override fun changed(change: FileChange) {
            signals += change.toString()
        }

        override fun overflow() {
            signals += "overflow"
        }

        override fun unavailable(reason: String) {
            signals += "unavailable $reason"
        }
    }

    /** Waits up to 10 s until the source handed a listener call to the executor. */
    private fun awaitPending() {
        val end = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        while (pending.isEmpty()) {
            if (System.nanoTime() > end) fail("no listener call was handed to the executor")
            Thread.onSpinWait()
        }
    }

    private fun runAll() = generateSequence { pending.poll() }.forEach { it.run() }

    /** Runs the listener calls until one of them is [signal], for up to 30 s (macOS polls). */
    private fun awaitSignal(recorder: Recorder, signal: String) {
        val end = System.nanoTime() + TimeUnit.SECONDS.toNanos(30)
        while (signal !in recorder.signals) {
            if (System.nanoTime() > end) fail("no signal: $signal; seen: ${recorder.signals}")
            runAll()
            Thread.onSpinWait()
        }
    }

    private fun videos(): Path = Files.createDirectory(root.resolve("videos"))

    private fun watch(source: WatchServiceDirectoryChangeSource, directory: Path, listener: DirectoryListener) =
        source.watch(directory.toString(), true, listener) as? WatchRegistration.Active ?: fail("watching $directory failed")

    @Test
    fun theListenerIsCalledOnlyByTheExecutor() {
        val videos = videos()
        val recorder = Recorder()
        watch(source(), videos, recorder)

        Files.writeString(videos.resolve("a.mp4"), "x")
        awaitPending()

        assertEquals(emptyList(), recorder.signals)
        runAll()
        assertTrue(recorder.signals.any { it.contains("a.mp4") }, "${recorder.signals}")
    }

    @Test
    fun aCancelledWatchGetsNothingThatWasAlreadyHandedToTheExecutor() {
        val videos = videos()
        val recorder = Recorder()
        val registration = watch(source(), videos, recorder)
        Files.writeString(videos.resolve("a.mp4"), "x")
        awaitPending()

        registration.subscription.cancel()
        runAll()

        assertEquals(emptyList(), recorder.signals)
    }

    @Test
    fun closingEndsTheThreadAndLaterWatchesFail() {
        val videos = videos()
        val source = source()
        watch(source, videos, Recorder())

        source.close()

        threads.single().join(TimeUnit.SECONDS.toMillis(10))
        assertFalse(threads.single().isAlive, "the watch thread still runs")
        assertTrue(source.watch(videos.toString(), true, Recorder()) is WatchRegistration.Failed)
    }

    @Test
    fun aWatchServiceThatIsNotTheNativeOneFails() {
        var closed = false
        val polling = object : WatchService {
            override fun close() {
                closed = true
            }

            override fun poll(): WatchKey? = null
            override fun poll(timeout: Long, unit: TimeUnit): WatchKey? = null
            override fun take(): WatchKey = throw InterruptedException()
        }

        val registration = source(newService = { polling }).watch(videos().toString(), true, Recorder())

        assertTrue(registration is WatchRegistration.Failed && "not natively" in registration.reason, "$registration")
        assertTrue(closed, "the unused watch service stays open")
        assertTrue(threads.isEmpty(), "a thread was started")
    }

    @Test
    fun aMissingDirectoryFails() {
        assertTrue(source().watch(root.resolve("missing").toString(), true, Recorder()) is WatchRegistration.Failed)
    }

    /** DEC F4: for example the inotify watch limit at the start; the core polls instead. */
    @Test
    fun aRegistrationErrorFailsWithItsReason() {
        failRegistration = IOException("User limit of inotify watches reached")

        val registration = source().watch(videos().toString(), true, Recorder())

        assertTrue(registration is WatchRegistration.Failed && "User limit" in registration.reason, "$registration")
    }

    /** DEC F5: a new subdirectory that cannot be watched makes the directory unavailable; the core's new watch then fails and it polls. */
    @Test
    fun aNewSubdirectoryThatCannotBeWatchedMakesTheDirectoryUnavailable() {
        val videos = videos()
        val recorder = Recorder()
        watch(source(fileTree = false), videos, recorder)
        failRegistration = IOException("User limit of inotify watches reached")

        Files.createDirectory(videos.resolve("season1"))
        val end = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        while (recorder.signals.none { it.startsWith("unavailable") }) {
            if (System.nanoTime() > end) fail("not unavailable: ${recorder.signals}")
            runAll()
            Thread.onSpinWait()
        }

        assertTrue(recorder.signals.last().contains("User limit"), "${recorder.signals}")
    }

    /**
     * The flaky contract test of PS10: a subdirectory that appears after its new parent was listed but before the
     * parent is registered gives no event; it must still be watched, not only reported.
     */
    @Test
    fun aSubdirectoryCreatedJustBeforeItsNewParentIsRegisteredIsWatched() {
        val videos = videos()
        val season = videos.resolve("season1")
        val part = season.resolve("part2")
        beforeRegister = { if (it == season) Files.createDirectory(part) }
        val recorder = Recorder()
        watch(source(fileTree = false), videos, recorder)

        Files.createDirectory(season)
        awaitSignal(recorder, FileChange.Created(part.toString()).toString())
        Files.writeString(part.resolve("e1.mp4"), "video")

        awaitSignal(recorder, FileChange.Created(part.resolve("e1.mp4").toString()).toString())
    }
}
