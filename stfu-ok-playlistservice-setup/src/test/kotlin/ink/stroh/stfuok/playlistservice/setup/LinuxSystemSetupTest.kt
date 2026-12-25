package ink.stroh.stfuok.playlistservice.setup

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** PS9 items 26, 29, 31-33, 36 (DEC Q310 a, Q311 a): a systemd system service, set up through the admin prompt. */
class LinuxSystemSetupTest {
    @TempDir
    lateinit var home: Path

    private val runner = RecordingRunner()
    private val command = ServiceCommand("/jdk/bin/java", "/opt/s.jar", "/data")
    private fun setup(desktop: Boolean = true) = LinuxSetup(home.resolve(".config"), home.resolve("etc"), "marco", runner, desktop = desktop)
    private val systemUnit get() = home.resolve("etc/systemd/system/stfu-ok-playlistservice.service")

    @Test
    fun theSystemServiceIsWrittenAndEnabledInOnePkexecCallWithTheUnitOnStandardInput() {
        setup().setUpSystem(command)

        val call = runner.commands.single()
        assertEquals(listOf("pkexec", "sh", "-c"), call.take(3))
        assertEquals(
            "cat > '$systemUnit' && systemctl daemon-reload && systemctl enable --now stfu-ok-playlistservice.service",
            call[3],
        )
        assertEquals(Definitions.systemdSystem(command, "marco"), runner.inputs.single())
    }

    @Test
    fun withoutADesktopSudoAsksInTheTerminal() {
        setup(desktop = false).setUpSystem(command)

        assertEquals("sudo", runner.commands.single().first())
    }

    @Test
    fun aRefusedAdminPromptChangesNothingAndSaysSo() {
        runner.answers["pkexec"] = CommandResult(126, "Not authorized")

        val result = setup().setUpSystem(command)

        assertIs<AdminRefused>(result.exceptionOrNull())
        assertEquals(1, runner.commands.size)
    }

    @Test
    fun switchingToTheSystemServiceRemovesTheUserOneAfterItRunsAndBack() {
        setup().setUpUser(command)
        Files.createDirectories(systemUnit.parent)
        runner.commands.clear()

        setup().switchToSystem(command)
        val userGone = !Files.exists(home.resolve(".config/systemd/user/stfu-ok-playlistservice.service"))
        Files.writeString(systemUnit, Definitions.systemdSystem(command, "marco"))
        val afterSwitch = runner.lines()
        runner.commands.clear()
        setup().switchToUser(command)

        assertEquals(true, afterSwitch.first().startsWith("pkexec sh -c cat >"), afterSwitch.toString())
        assertEquals("systemctl --user disable --now stfu-ok-playlistservice.service", afterSwitch[1])
        assertEquals(true, userGone)
        assertEquals(true, runner.lines().first().startsWith("pkexec sh -c systemctl disable --now stfu-ok-playlistservice.service"), runner.lines().toString())
        assertEquals("systemctl --user enable --now stfu-ok-playlistservice.service", runner.lines().last())
    }

    @Test
    fun removingAndStartingTheSystemServiceAsksForAdminRightsAgain() {
        Files.createDirectories(systemUnit.parent)
        Files.writeString(systemUnit, Definitions.systemdSystem(command, "marco"))

        setup().start()
        setup().stop()
        setup().removeSystem()

        assertEquals(
            listOf(
                "pkexec systemctl start stfu-ok-playlistservice.service",
                "pkexec systemctl stop stfu-ok-playlistservice.service",
                "pkexec sh -c systemctl disable --now stfu-ok-playlistservice.service; rm -f '$systemUnit' && systemctl daemon-reload",
            ),
            runner.lines(),
        )
    }

    @Test
    fun removingTheUserServiceStopsItAndDeletesItsUnit() {
        setup().setUpUser(command)
        runner.commands.clear()

        setup().removeUser()

        assertEquals(false, Files.exists(home.resolve(".config/systemd/user/stfu-ok-playlistservice.service")))
        assertEquals(listOf("systemctl --user disable --now stfu-ok-playlistservice.service", "systemctl --user daemon-reload"), runner.lines())
    }
}
