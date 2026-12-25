package ink.stroh.stfuok.playlistservice.setup

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/** PS9 items 7, 9, 12: a launchd agent on macOS. */
class MacSetupTest {
    @TempDir
    lateinit var home: Path

    private val runner = RecordingRunner()
    private val command = ServiceCommand("/jdk/bin/java", "/opt/s.jar", "/data")
    private fun setup() = MacSetup(home, home.resolve("Library-root"), 501, runner) { true }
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
}
