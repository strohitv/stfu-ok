package ink.stroh.stfuok.adapter.system

import ink.stroh.stfuok.core.port.outbound.EndActionResult
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Windows and macOS shut down through a system program (DEC H3, H4); a fake runner, so nothing happens. */
class CommandShutdownTest {
    private val ran = mutableListOf<List<String>>()
    private var result = CommandResult(0, "")
    private var failure: IOException? = null
    private val runner = CommandRunner { command -> ran += command; failure?.let { throw it }; result }

    @Test
    fun windowsRunsShutdownExeAtOnceWithoutForcing() {
        CommandShutdown.windows("C:\\Windows", runner).shutDown()

        assertEquals(listOf(listOf("C:\\Windows\\System32\\shutdown.exe", "/s", "/t", "0")), ran)
    }

    @Test
    fun macOsAsksSystemEventsToShutDown() {
        CommandShutdown.macOs(runner).shutDown()

        assertEquals(listOf(listOf("/usr/bin/osascript", "-e", "tell application \"System Events\" to shut down")), ran)
    }

    @Test
    fun exitCodeZeroIsDone() {
        assertEquals(EndActionResult.Done, CommandShutdown.macOs(runner).shutDown())
    }

    /** For example a refused Automation permission on macOS (-1743). */
    @Test
    fun anotherExitCodeFailsWithTheOutput() {
        result = CommandResult(1, "Not authorized to send Apple events to System Events. (-1743)")

        val shutdown = CommandShutdown.macOs(runner).shutDown()

        assertEquals(EndActionResult.Failed("osascript ended with 1: Not authorized to send Apple events to System Events. (-1743)"), shutdown)
    }

    @Test
    fun aProgramThatCannotStartFails() {
        failure = IOException("Cannot run program")

        val shutdown = CommandShutdown.windows("C:\\Windows", runner).shutDown()

        assertTrue(shutdown is EndActionResult.Failed && "Cannot run program" in shutdown.reason, "$shutdown")
    }
}
