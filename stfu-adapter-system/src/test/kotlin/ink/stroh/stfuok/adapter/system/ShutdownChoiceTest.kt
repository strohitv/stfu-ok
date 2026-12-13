package ink.stroh.stfuok.adapter.system

import ink.stroh.stfuok.core.port.outbound.EndActionResult
import java.util.ResourceBundle
import java.util.function.Supplier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.fail

/** The shutdown mechanism is chosen once at startup (DEC H6); without one, shutting down fails and never happens. */
class ShutdownChoiceTest {

    private class RecordingLogger : System.Logger {
        val lines = mutableListOf<String>()
        override fun getName() = "test"
        override fun isLoggable(level: System.Logger.Level) = true
        override fun log(level: System.Logger.Level, bundle: ResourceBundle?, msg: String?, thrown: Throwable?) {
            lines += "$level $msg"
        }

        override fun log(level: System.Logger.Level, bundle: ResourceBundle?, format: String?, vararg params: Any?) {
            lines += "$level ${java.text.MessageFormat.format(format, *params)}"
        }

        override fun log(level: System.Logger.Level, msgSupplier: Supplier<String>) {
            lines += "$level ${msgSupplier.get()}"
        }
    }

    private val log = RecordingLogger()
    private val existing = mutableSetOf<String>()
    private var logind: Result<String> = Result.success("yes")

    private fun choose(os: String, env: Map<String, String> = mapOf("SystemRoot" to "C:\\Windows")) =
        ShutdownChoice.choose(os, env, { it in existing }, { logind }, log)

    @Test
    fun windowsUsesShutdownExeFromTheSystemRoot() {
        existing += "C:\\Windows\\System32\\shutdown.exe"

        val shutdown = assertIs<CommandShutdown>(choose("Windows 11"))

        assertEquals("C:\\Windows\\System32\\shutdown.exe", shutdown.command.first())
    }

    @Test
    fun windowsWithoutShutdownExeCannotShutDown() {
        val result = choose("Windows 11").shutDown()

        assertEquals(EndActionResult.Failed("shutdown not supported on Windows 11: C:\\Windows\\System32\\shutdown.exe is missing"), result)
    }

    @Test
    fun macOsUsesOsascript() {
        existing += "/usr/bin/osascript"

        assertEquals("/usr/bin/osascript", assertIs<CommandShutdown>(choose("Mac OS X")).command.first())
    }

    @Test
    fun macOsWithoutOsascriptCannotShutDown() {
        assertIs<EndActionResult.Failed>(choose("Mac OS X").shutDown())
    }

    @Test
    fun linuxUsesLogindWhenItAnswers() {
        assertIs<LogindShutdown>(choose("Linux"))
    }

    /** "challenge" may become "yes" later (another user logs out), so logind is used; it asks again when shutting down. */
    @Test
    fun linuxUsesLogindAlsoWhenItWouldNotAllowItNow() {
        logind = Result.success("challenge")

        assertIs<LogindShutdown>(choose("Linux"))
    }

    @Test
    fun linuxWithoutLogindCannotShutDown() {
        logind = Result.failure(IllegalStateException("no system bus"))

        assertEquals(EndActionResult.Failed("shutdown not supported on Linux: no system bus"), choose("Linux").shutDown())
    }

    @Test
    fun anotherSystemCannotShutDownAndNothingIsAsked() {
        val shutdown = ShutdownChoice.choose("FreeBSD", emptyMap(), { fail("asked") }, { fail("asked") }, log)

        assertEquals(EndActionResult.Failed("shutdown not supported on FreeBSD"), shutdown.shutDown())
    }

    @Test
    fun theChoiceIsLogged() {
        logind = Result.success("challenge")
        choose("Linux")
        choose("FreeBSD")

        assertEquals(
            listOf("INFO Shutdown through logind (CanPowerOff: challenge)", "INFO Shutdown is not supported: shutdown not supported on FreeBSD"),
            log.lines,
        )
    }
}
