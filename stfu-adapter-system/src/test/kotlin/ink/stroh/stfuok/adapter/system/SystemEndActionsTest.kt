package ink.stroh.stfuok.adapter.system

import ink.stroh.stfuok.core.domain.EndAction
import ink.stroh.stfuok.core.port.outbound.EndActionResult
import ink.stroh.stfuok.core.port.outbound.EndCommand
import ink.stroh.stfuok.testkit.EndActionContract
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ThreadFactory
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The end actions (ADD 8, DEC H2, H6) with a fake shutdown and a fake exit hook; nothing real happens. */
class SystemEndActionsTest : EndActionContract() {
    private val done = mutableListOf<String>()
    private var shutdownResult: () -> EndActionResult = { done += "shutdown"; EndActionResult.Done }
    private var hook: () -> Unit = { synchronized(done) { done += "exit" } }
    private var started: (EndCommand, Boolean) -> EndActionResult = { command, toFile -> synchronized(done) { done += "start $command file=$toFile" }; EndActionResult.Done }
    private val threads = mutableListOf<Thread>()
    private val factory = ThreadFactory { task -> Thread(task, "exit-test").also { threads += it } }

    override val port = SystemEndActions({ shutdownResult() }, { hook() }, { command, toFile -> started(command, toFile) }, factory)

    override fun effects(): List<String> = threads.onEach { it.join(10_000) }.let { synchronized(done) { done.toList() } }

    override fun breakTheMechanism() {
        shutdownResult = { throw IllegalStateException("no shutdown") }
        hook = { throw IllegalStateException("no exit") }
        started = { _, _ -> throw IllegalStateException("no process") }
    }

    /** DEC Q117: started counts as done; the app stays open. */
    @Test
    fun aCommandIsStartedAndTheAppStaysOpen() {
        val result = port.run(EndCommand.CommandLine("backup"), closeApp = false)

        assertEquals(EndActionResult.Done, result)
        assertEquals(listOf("start CommandLine(text=backup) file=false"), effects())
    }

    /** DEC Q121, I7: the output goes to the log file, then the app closes on its own thread. */
    @Test
    fun withCloseAppTheAppClosesAfterTheStart() {
        val result = port.run(EndCommand.Script("/s/after.sh"), closeApp = true)

        assertEquals(EndActionResult.Done, result)
        assertEquals(listOf("start Script(path=/s/after.sh) file=true", "exit"), effects())
        assertEquals(1, threads.size)
    }

    /** DEC I7: a failed start keeps the app open. */
    @Test
    fun aFailedStartKeepsTheAppOpen() {
        started = { _, _ -> EndActionResult.Failed("the script /s/after.sh is gone") }

        val result = port.run(EndCommand.Script("/s/after.sh"), closeApp = true)

        assertEquals(EndActionResult.Failed("the script /s/after.sh is gone"), result)
        assertEquals(emptyList(), effects())
    }

    @Test
    fun aThrowingStartFailsInsteadOfThrowing() {
        started = { _, _ -> throw IllegalStateException("broken") }

        val result = port.run(EndCommand.CommandLine("backup"), closeApp = true)

        assertTrue(result is EndActionResult.Failed && "broken" in result.reason, "$result")
        assertEquals(emptyList(), effects())
    }

    @Test
    fun shutDownUsesTheShutdownOfThisSystem() {
        assertEquals(EndActionResult.Done, port.perform(EndAction.SHUT_DOWN))
        assertEquals(listOf("shutdown"), effects())
    }

    @Test
    fun aFailingShutdownIsReportedWithItsReason() {
        shutdownResult = { EndActionResult.Failed("refused") }

        assertEquals(EndActionResult.Failed("refused"), port.perform(EndAction.SHUT_DOWN))
    }

    @Test
    fun aThrowingShutdownFailsInsteadOfThrowing() {
        shutdownResult = { throw IllegalStateException("broken") }

        val result = port.perform(EndAction.SHUT_DOWN)

        assertTrue(result is EndActionResult.Failed && "broken" in result.reason, "$result")
    }

    /** DEC H2: closing waits for the core executor, so the hook must not run on the caller's thread. */
    @Test
    fun closingTheProgramRunsTheExitHookOnItsOwnThreadAndReturnsAtOnce() {
        val release = CountDownLatch(1)
        var hookThread: Thread? = null
        hook = { hookThread = Thread.currentThread(); release.await(10, TimeUnit.SECONDS); synchronized(done) { done += "exit" } }

        val result = port.perform(EndAction.CLOSE_PROGRAM)
        val beforeRelease = synchronized(done) { done.toList() }
        release.countDown()

        assertEquals(EndActionResult.Done, result)
        assertEquals(listOf(emptyList(), listOf("exit")), listOf(beforeRelease, effects()))
        assertEquals(threads.single(), hookThread)
    }
}
