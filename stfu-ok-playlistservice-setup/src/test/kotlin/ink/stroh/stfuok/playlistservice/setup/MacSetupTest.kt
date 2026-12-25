package ink.stroh.stfuok.playlistservice.setup

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** PS9 items 7, 9, 12: a launchd agent on macOS. */
class MacSetupTest {
    @TempDir
    lateinit var home: Path

    private val runner = RecordingRunner()
    private val command = ServiceCommand("/jdk/bin/java", "/opt/s.jar", "/data")
    private fun setup() = MacSetup(home, home.resolve("Library-root"), 501, runner, exists = { true }, user = "marco", temp = home)
    private val plist get() = home.resolve("Library/LaunchAgents/ink.stroh.stfu-ok-playlistservice.plist")

    @Test
    fun aLaunchAgentIsWrittenAndBootstrappedIntoTheUsersSession() {
        setup().setUpUser(command)
        val state = setup().state()
        runner.commands.clear()
        setup().stop()
        setup().start()

        assertEquals(Definitions.launchAgent(command), Files.readString(plist))
        assertEquals(SetupState(SetupKind.USER), state)
        assertEquals(listOf("launchctl bootout gui/501/ink.stroh.stfu-ok-playlistservice", "launchctl bootstrap gui/501 $plist"), runner.lines())
    }

    /** PS9 items 27, 29 (DEC Q310 a): one password dialog copies the LaunchDaemon into place and loads it. */
    @Test
    fun theSystemServiceGoesThroughThePasswordDialogAndARefusalChangesNothing() {
        setup().setUpSystem(command)
        val call = runner.commands.single()
        runner.answers["osascript"] = CommandResult(1, "execution error: User canceled. (-128)")
        val refused = setup().setUpSystem(command)

        assertEquals(listOf("osascript", "-e"), call.take(2))
        assertTrue(call[2].startsWith("do shell script ") && call[2].endsWith(" with administrator privileges"), call[2])
        assertTrue("launchctl bootstrap system" in call[2] && "chown root:wheel" in call[2], call[2])
        assertIs<AdminRefused>(refused.exceptionOrNull())
        assertEquals(emptyList(), Files.list(home).filter { it.fileName.toString().endsWith(".plist") }.toList())
    }
}
