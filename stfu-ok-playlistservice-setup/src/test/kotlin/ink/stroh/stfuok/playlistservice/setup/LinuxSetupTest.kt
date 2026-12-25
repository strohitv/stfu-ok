package ink.stroh.stfuok.playlistservice.setup

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** PS9 items 5, 6, 9-12: a systemd user service on Linux. */
class LinuxSetupTest {
    @TempDir
    lateinit var home: Path

    private val runner = RecordingRunner()
    private val command = ServiceCommand("/jdk/bin/java", "/opt/s.jar", "/data")
    private fun setup(exists: (String) -> Boolean = { true }) = LinuxSetup(home.resolve(".config"), home.resolve("etc"), "marco", runner, exists)
    private val unit get() = home.resolve(".config/systemd/user/stfu-ok-playlistservice.service")

    @Test
    fun aUserServiceIsWrittenReloadedAndEnabledAtOnce() {
        val result = setup().setUpUser(command)

        assertEquals(Result.success(Unit), result)
        assertEquals(Definitions.systemdUser(command), Files.readString(unit))
        assertEquals(listOf("systemctl --user daemon-reload", "systemctl --user enable --now stfu-ok-playlistservice.service"), runner.lines())
    }

    @Test
    fun lingeringIsAskedForWithLoginctlAndThroughPkexecWhenThatIsRefused() {
        runner.answers["loginctl enable-linger"] = CommandResult(1, "Access denied")

        setup().enableLinger()

        assertEquals(listOf("loginctl enable-linger marco", "pkexec loginctl enable-linger marco"), runner.lines())
    }

    @Test
    fun theStateComesFromTheDefinitionsAndAMissingJarMakesItStale() {
        val none = setup().state()
        setup().setUpUser(command)
        val user = setup().state()
        val stale = setup(exists = { it != "/opt/s.jar" }).state()

        assertEquals(SetupState(SetupKind.NONE), none)
        assertEquals(SetupState(SetupKind.USER), user)
        assertEquals(SetupState(SetupKind.USER, stale = true), stale)
    }

    @Test
    fun aFailingCommandGivesItsOutputAndLeavesNoHalfWrittenUnit() {
        runner.answers["systemctl --user enable"] = CommandResult(1, "Failed to connect to bus")

        val result = setup().setUpUser(command)

        assertEquals("Failed to connect to bus", result.exceptionOrNull()?.message)
        assertEquals(false, Files.exists(unit))
        assertTrue(runner.lines().last().startsWith("systemctl --user daemon-reload"), runner.lines().toString())
    }

    @Test
    fun aSetUpServiceStartsAndStopsThroughSystemctl() {
        setup().setUpUser(command)
        runner.commands.clear()

        setup().start()
        setup().stop()

        assertEquals(listOf("systemctl --user start stfu-ok-playlistservice.service", "systemctl --user stop stfu-ok-playlistservice.service"), runner.lines())
    }
}
