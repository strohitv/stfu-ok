package ink.stroh.stfuok.playlistservice.setup

import org.junit.jupiter.api.io.TempDir
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** PS9 items 8, 9, 12: a Task Scheduler task on Windows. */
class WindowsSetupTest {
    @TempDir
    lateinit var temp: Path

    private val runner = RecordingRunner()
    private val command = ServiceCommand("C:\\jdk\\bin\\javaw.exe", "C:\\stfu\\s.jar", "C:\\data")
    private fun setup() = WindowsSetup("PC\\marco", temp, runner) { true }

    @Test
    fun theTaskIsCreatedFromItsXmlAndStarted() {
        val xmls = mutableListOf<String>()
        val reading = object : CommandRunner {
            override fun run(command: List<String>, input: String?): CommandResult {
                if ("/XML" in command && "/Create" in command) xmls += String(Files.readAllBytes(Path.of(command[command.indexOf("/XML") + 1])), StandardCharsets.UTF_16)
                return runner.run(command, input)
            }
        }

        WindowsSetup("PC\\marco", temp, reading) { true }.setUpUser(command)

        assertEquals(listOf(Definitions.windowsLogonTask(command, "PC\\marco")), xmls)
        assertEquals("schtasks /Create /TN STFU-OK Playlistservice /XML", runner.lines()[0].substringBefore(" ${temp.toString().take(3)}").trim())
        assertEquals("schtasks /Run /TN STFU-OK Playlistservice", runner.lines()[1])
    }

    @Test
    fun theStateComesFromTheTasksTriggerAndATaskStopsAndStarts() {
        runner.answers["schtasks /Query"] = CommandResult(1, "ERROR: The system cannot find the file specified.")
        val none = setup().state()
        runner.answers["schtasks /Query"] = CommandResult(0, Definitions.windowsLogonTask(command, "PC\\marco"))
        val user = setup().state()
        runner.commands.clear()
        setup().stop()
        setup().start()

        assertEquals(SetupState(SetupKind.NONE) to SetupState(SetupKind.USER), none to user)
        assertEquals(listOf("schtasks /End /TN STFU-OK Playlistservice", "schtasks /Run /TN STFU-OK Playlistservice"), runner.lines().filterNot { "/Query" in it })
    }

    /** PS9 items 28, 29, 33 (DEC Q310 a, Q327 a): the task at system start comes through the UAC prompt. */
    @Test
    fun theSystemTaskIsCreatedThroughAnElevatedSchtasksAndARefusalSaysSo() {
        setup().setUpSystem(command)
        val created = runner.lines().first()
        runner.answers["powershell.exe"] = CommandResult(1, "The operation was canceled by the user.")
        val refused = setup().setUpSystem(command)
        runner.commands.clear()
        runner.answers.remove("powershell.exe")
        setup().removeSystem()

        assertTrue(created.startsWith("powershell.exe -NoProfile -NonInteractive -Command \$p = Start-Process schtasks -Verb RunAs"), created)
        assertTrue("/Create /TN \"STFU-OK Playlistservice (System)\" /XML" in created, created)
        assertIs<AdminRefused>(refused.exceptionOrNull())
        assertTrue(runner.lines().all { it.startsWith("powershell.exe") }, runner.lines().toString())
        assertTrue("/Delete /TN \"STFU-OK Playlistservice (System)\" /F" in runner.lines().last(), runner.lines().toString())
    }
}
