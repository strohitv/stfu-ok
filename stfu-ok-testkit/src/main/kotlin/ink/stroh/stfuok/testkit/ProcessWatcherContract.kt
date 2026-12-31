package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.ProcessWatch
import ink.stroh.stfuok.core.port.outbound.ProcessWatcherPort
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * What a real process watcher does with real programs (ADD 8, DEC Q14, H7): a tiny Java program, started from source
 * with the running JDK's launcher, that runs until its input is closed. Listener calls go through an executor the
 * test runs, like the core executor in the app.
 */
abstract class ProcessWatcherContract {

    @TempDir
    lateinit var tempDir: Path

    /** The listener calls handed over, not yet run. */
    protected val pending = LinkedBlockingQueue<Runnable>()

    protected abstract fun createWatcher(executor: (Runnable) -> Unit): ProcessWatcherPort

    private val watcher by lazy { createWatcher { pending += it } }
    private val programs = mutableListOf<Process>()

    @AfterEach
    fun endPrograms() = programs.forEach { it.destroyForcibly() }

    private fun startProgram(): Process {
        val source = tempDir.resolve("Wait.java")
        if (!Files.exists(source)) {
            Files.writeString(source, "public class Wait { public static void main(String[] a) throws Exception { while (System.in.read() != -1) { } } }")
        }
        val java = Path.of(System.getProperty("java.home"), "bin", "java").toString()
        return ProcessBuilder(java, source.toString()).redirectErrorStream(true).start().also { programs += it }
    }

    private fun Process.end() {
        outputStream.close()
        if (!waitFor(30, TimeUnit.SECONDS)) fail("the program did not end")
    }

    /** Runs the handed-over calls until [calls] reaches [count]; up to 10 s. */
    private fun awaitCalls(calls: () -> Int, count: Int) {
        val end = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        while (calls() < count) {
            val left = end - System.nanoTime()
            if (left <= 0) fail("${calls()} of $count listener calls")
            pending.poll(left, TimeUnit.NANOSECONDS)?.run()
        }
    }

    @Test
    fun aRunningProgramIsListedWithItsIdAndName() {
        val program = startProgram()

        val listed = watcher.list().singleOrNull { it.pid == program.pid() } ?: fail("not listed: ${program.pid()}")

        assertTrue(listed.name.lowercase().startsWith("java"), "name: ${listed.name}")
        assertTrue(listed.description.isNotBlank(), "no description")
    }

    @Test
    fun theAppItselfIsNotListed() {
        assertTrue(watcher.list().none { it.pid == ProcessHandle.current().pid() })
    }

    @Test
    fun anEndedProgramIsReportedOnceThroughTheExecutor() {
        val program = startProgram()
        var calls = 0
        val watch = watcher.watch(program.pid()) { calls++ }

        program.end()
        awaitCalls({ calls }, 1)
        generateSequence { pending.poll(200, TimeUnit.MILLISECONDS) }.forEach { it.run() }

        assertTrue(watch is ProcessWatch.Watching, "$watch")
        assertEquals(1, calls)
    }

    @Test
    fun aKilledProgramIsReportedToo() {
        val program = startProgram()
        var calls = 0
        watcher.watch(program.pid()) { calls++ }

        program.destroyForcibly().waitFor(30, TimeUnit.SECONDS)

        awaitCalls({ calls }, 1)
    }

    @Test
    fun aProgramThatHasEndedIsAlreadyEnded() {
        val program = startProgram()
        program.end()

        assertEquals(ProcessWatch.AlreadyEnded, watcher.watch(program.pid()) { fail("called") })
    }

    /** A second watch on the same program shows that the end was reported; the cancelled one stays silent. */
    @Test
    fun aCancelledWatchReportsNothing() {
        val program = startProgram()
        var cancelledCalls = 0
        var keptCalls = 0
        val cancelled = watcher.watch(program.pid()) { cancelledCalls++ } as ProcessWatch.Watching
        watcher.watch(program.pid()) { keptCalls++ }

        cancelled.subscription.cancel()
        program.end()
        awaitCalls({ keptCalls }, 1)
        generateSequence { pending.poll(200, TimeUnit.MILLISECONDS) }.forEach { it.run() }

        assertEquals(0, cancelledCalls)
    }
}
