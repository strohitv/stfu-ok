package ink.stroh.stfuok.adapter.updater

import ink.stroh.stfuok.core.port.outbound.UpdateStepResult
import org.junit.jupiter.api.io.TempDir
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The hand-over to the per-OS helper (DEC Q127, Q128, Q130, J6, J7) with a fake process starter; nothing is installed. */
class HelperUpdateInstallerTest {
    @TempDir
    lateinit var temp: Path

    private val started = mutableListOf<List<String>>()
    private var startFailure: IOException? = null
    private val clock = Clock.fixed(Instant.parse("2026-12-13T10:15:30Z"), ZoneOffset.UTC)

    private fun installer(platform: UpdatePlatform, appPath: String?) = HelperUpdateInstaller(
        platform, appPath, temp.resolve("updates"), temp.resolve("logs"), 4242, clock,
    ) { command -> startFailure?.let { throw it }; started += command }

    private val windows = UpdatePlatform("windows", "x64", packaged = true, linuxPackage = null)
    private val mac = UpdatePlatform("macos", "aarch64", packaged = true, linuxPackage = null)
    private val log by lazy { temp.resolve("logs").resolve("updater-20261213T101530Z.log").toString() }

    @Test
    fun windowsStartsThePowerShellHelperWithMsiexec() {
        val result = installer(windows, "C:\\Users\\me\\AppData\\Local\\stfu-ok\\stfu-ok.exe").install("C:\\data\\updates\\stfu-ok-1.2.0-windows-x64.msi")

        val script = temp.resolve("updates").resolve("update-windows.ps1")
        assertEquals(UpdateStepResult.Done, result)
        assertEquals(
            listOf(
                listOf(
                    "powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass", "-WindowStyle", "Hidden", "-File", script.toString(),
                    "-AppPid", "4242", "-Installer", "C:\\data\\updates\\stfu-ok-1.2.0-windows-x64.msi",
                    "-App", "C:\\Users\\me\\AppData\\Local\\stfu-ok\\stfu-ok.exe", "-Log", log, "-Msiexec", "msiexec.exe",
                ),
            ),
            started,
        )
        assertTrue("Wait-Process" in Files.readString(script))
    }

    /** jpackage's launcher is <bundle>.app/Contents/MacOS/<name>; the helper replaces the whole bundle. */
    @Test
    fun macOsStartsTheShellHelperForTheBundle() {
        val result = installer(mac, "/Applications/stfu-ok.app/Contents/MacOS/stfu-ok").install("/data/updates/stfu-ok-1.2.0-macos-aarch64.zip")

        val script = temp.resolve("updates").resolve("update-macos.sh")
        assertEquals(UpdateStepResult.Done, result)
        assertEquals(
            listOf(
                listOf(
                    "/bin/sh", script.toString(), "4242", "/data/updates/stfu-ok-1.2.0-macos-aarch64.zip", "/Applications/stfu-ok.app", log,
                    "/usr/bin/ditto", "/usr/bin/xattr", "/usr/bin/open",
                ),
            ),
            started,
        )
        assertTrue("ditto" in Files.readString(script))
    }

    /** DEC J3, Q131: without the packaged launcher, and on Linux, nothing is handed over. */
    @Test
    fun anInstallationThatIsUpdatedByHandFails() {
        val results = listOf(
            installer(windows, null), installer(UpdatePlatform("linux", "x64", packaged = true, linuxPackage = "deb"), "/opt/stfu-ok/bin/stfu-ok"),
            installer(mac, "/opt/elsewhere/stfu-ok"),
        ).map { it.install("/data/updates/x") }

        assertEquals(List(3) { UpdateStepResult.Failed("this installation is updated by hand") }, results)
        assertEquals(emptyList(), started)
    }

    @Test
    fun aHelperThatCannotStartFails() {
        startFailure = IOException("powershell.exe not found")

        val result = installer(windows, "C:\\stfu-ok\\stfu-ok.exe").install("C:\\data\\updates\\a.msi")

        assertEquals(UpdateStepResult.Failed("the update helper cannot start: powershell.exe not found"), result)
    }
}
