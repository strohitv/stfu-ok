package ink.stroh.stfuok.adapter.system

import ink.stroh.stfuok.core.port.outbound.EndActionResult
import ink.stroh.stfuok.core.port.outbound.EndCommand
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.ResourceBundle
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import java.util.function.Supplier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Command lines and scripts really started on this OS (DEC Q115-Q117, Q121, I5-I7): Linux here, Windows and macOS
 * in CI. The home folder and the logs folder are temporary folders; the commands only print.
 */
class EndCommandRunnerIT {

    @TempDir
    lateinit var temp: Path

    private val windows = System.getProperty("os.name").lowercase().startsWith("windows")
    private val home by lazy { Files.createDirectories(temp.resolve("home")).toRealPath() }
    private val logs by lazy { temp.resolve("logs") }
    private val log = ThreadSafeLogger()
    private val clock = Clock.fixed(Instant.parse("2026-12-13T10:15:30Z"), ZoneOffset.UTC)
    private val runner by lazy { EndCommandRunner(System.getProperty("os.name"), home, logs, clock, log) }

    private class ThreadSafeLogger : System.Logger {
        val entries = CopyOnWriteArrayList<String>()
        override fun getName() = "test"
        override fun isLoggable(level: System.Logger.Level) = true
        override fun log(level: System.Logger.Level, bundle: ResourceBundle?, msg: String?, thrown: Throwable?) {
            entries += "${level.name} $msg"
        }

        override fun log(level: System.Logger.Level, bundle: ResourceBundle?, format: String?, vararg params: Any?) {
            entries += "${level.name} ${java.text.MessageFormat.format(format, *params)}"
        }

        override fun log(level: System.Logger.Level, msgSupplier: Supplier<String>) {
            entries += "${level.name} ${msgSupplier.get()}"
        }
    }

    /** Waits up to 30 s for a log entry about the end of the command. */
    private fun ended(): String {
        val end = System.nanoTime() + TimeUnit.SECONDS.toNanos(30)
        while (true) {
            log.entries.firstOrNull { " ended with " in it }?.let { return it }
            if (System.nanoTime() > end) fail("the end was not logged: ${log.entries}")
            Thread.onSpinWait()
        }
    }

    private fun command(text: String) = runner.start(EndCommand.CommandLine(text), toLogFile = false)

    @Test
    fun aCommandLineRunsAndItsOutputIsLoggedWithExitCodeZero() {
        assertEquals(EndActionResult.Done, command("echo stfu-ok-end"))

        val entry = ended()
        assertTrue(entry.startsWith("INFO End action command line ended with 0") && "stfu-ok-end" in entry, entry)
    }

    @Test
    fun anotherExitCodeIsLoggedAsWarning() {
        command("echo failing && exit 3")

        val entry = ended()
        assertTrue(entry.startsWith("WARNING End action command line ended with 3") && "failing" in entry, entry)
    }

    @Test
    fun onlyTheLastTwentyLinesAreLogged() {
        command(if (windows) "for /L %i in (1,1,30) do @echo line%i" else "for i in $(seq 1 30); do echo line\$i; done")

        val lines = ended().lines().drop(1).map { it.trim() }
        assertEquals((11..30).map { "line$it" }, lines)
    }

    @Test
    fun theCommandRunsInTheHomeFolder() {
        command(if (windows) "cd" else "pwd")

        assertEquals(home.toString(), ended().lines()[1].trim())
    }

    @Test
    fun theScriptsOfThisSystemRun() {
        val scripts = if (windows) {
            listOf(script("ende.bat", "@echo from-bat"), script("ende.ps1", "Write-Output from-ps1"))
        } else {
            listOf(script("ende.sh", "echo from-sh").also { it.toFile().setExecutable(true) }, script("plain.sh", "echo from-plain"))
        }
        val outputs = scripts.map { path ->
            log.entries.clear()
            assertEquals(EndActionResult.Done, runner.start(EndCommand.Script(path.toString()), toLogFile = false))
            ended().lines().drop(1).joinToString().trim()
        }

        assertEquals(if (windows) listOf("from-bat", "from-ps1") else listOf("from-sh", "from-plain"), outputs)
    }

    /** DEC Q120: the script was checked at the start of the run; one gone by its end fails then. */
    @Test
    fun aScriptThatIsGoneFails() {
        val missing = temp.resolve(if (windows) "gone.bat" else "gone.sh").toString()

        assertEquals(EndActionResult.Failed("the script $missing is gone"), runner.start(EndCommand.Script(missing), toLogFile = false))
    }

    @Test
    fun anUnsupportedScriptTypeFailsOnWindows() {
        val text = script("ende.txt", "echo x").toString()

        val result = runner.start(EndCommand.Script(text), toLogFile = false)

        if (windows) assertTrue(result is EndActionResult.Failed && "only .bat, .cmd and .ps1" in result.reason, "$result")
        else assertEquals(EndActionResult.Done, result)
    }

    /** DEC Q121, I7: when the app closes, the output goes to a file in the logs folder, whose name is logged. */
    @Test
    fun withTheLogFileTheOutputGoesToAFileInTheLogsFolder() {
        val result = runner.start(EndCommand.CommandLine("echo into-the-file"), toLogFile = true)

        val file = logs.resolve("end-action-20261213T101530Z.log")
        val end = System.nanoTime() + TimeUnit.SECONDS.toNanos(30)
        while (!Files.exists(file) || "into-the-file" !in Files.readString(file)) {
            if (System.nanoTime() > end) fail("no output in $file")
            Thread.onSpinWait()
        }
        assertEquals(EndActionResult.Done, result)
        assertEquals(listOf("INFO Started the end action command line; its output goes to $file"), log.entries)
    }

    private fun script(name: String, text: String): Path = Files.writeString(temp.resolve(name), text + System.lineSeparator())
}
