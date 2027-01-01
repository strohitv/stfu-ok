package ink.stroh.stfuok.adapter.updater

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * The Windows helper script really run with PowerShell (DEC Q127, Q130, J6, J7); msiexec and the app are stand-ins
 * (.cmd files) that record their calls, so nothing is installed. Only part of the Windows build (pom profile).
 */
class WindowsHelperScriptIT {
    @TempDir
    lateinit var temp: Path

    private val log by lazy { temp.resolve("logs").resolve("updater.log") }
    private val msiexecCalls by lazy { temp.resolve("msiexec.txt") }
    private val appStarted by lazy { temp.resolve("started.txt") }
    private val installer by lazy { Files.writeString(temp.resolve("stfu-ok-1.2.0-windows-x64.msi"), "msi") }
    private val programs = mutableListOf<Process>()

    @AfterEach
    fun end() = programs.forEach { it.destroyForcibly() }

    private fun cmd(name: String, text: String): String = Files.writeString(temp.resolve(name), "@echo off\r\n$text\r\n").toString()

    private fun msiexec(code: Int) = cmd("msiexec-$code.cmd", "echo %* > \"$msiexecCalls\"\r\nexit /b $code")
    private val app by lazy { cmd("app.cmd", "echo started > \"$appStarted\"") }

    private fun helper(pid: Long, msiexec: String): Process {
        val script = Files.createDirectories(temp.resolve("updates")).resolve("update-windows.ps1")
        HelperUpdateInstaller::class.java.getResourceAsStream("update-windows.ps1")!!.use { Files.copy(it, script) }
        return ProcessBuilder(
            "powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File", script.toString(),
            "-AppPid", pid.toString(), "-Installer", installer.toString(), "-App", app, "-Log", log.toString(), "-Msiexec", msiexec,
        ).redirectErrorStream(true).start().also { programs += it }
    }

    private fun Process.ended() = assertTrue(waitFor(60, TimeUnit.SECONDS), "the helper did not end")

    private fun awaitAppStart() {
        val end = System.nanoTime() + TimeUnit.SECONDS.toNanos(30)
        while (!appStarted.exists()) {
            if (System.nanoTime() > end) fail("the app was not started again")
            Thread.onSpinWait()
        }
    }

    /** A program that runs until its input is closed, standing in for the app. */
    private fun runningApp(): Process = ProcessBuilder("cmd.exe", "/c", "set /p line=").start().also { programs += it }

    private fun endedPid(): Long = ProcessBuilder("cmd.exe", "/c", "exit 0").start().also { it.waitFor(30, TimeUnit.SECONDS) }.pid()

    @Test
    fun theHelperWaitsForTheAppInstallsPassivelyAndStartsTheApp() {
        val app = runningApp()
        val helper = helper(app.pid(), msiexec(0))

        val waited = !helper.waitFor(3, TimeUnit.SECONDS)
        app.outputStream.close()
        helper.ended()
        awaitAppStart()

        assertTrue(waited, "the helper did not wait for the app")
        val call = msiexecCalls.readText()
        assertTrue("/i" in call && "/passive" in call && "stfu-ok-1.2.0-windows-x64.msi" in call, call)
        assertFalse(installer.exists(), "the installer is still there")
        assertEquals("updated", log.readText().lines().last { it.isNotBlank() }.substringAfter(' '))
    }

    /** DEC Q130: a failed install keeps the old version, which starts again; the log names the exit code. */
    @Test
    fun aFailedInstallIsLoggedAndTheOldVersionStarts() {
        helper(endedPid(), msiexec(1603)).ended()
        awaitAppStart()

        assertTrue("install failed: msiexec ended with 1603; the old version stays" in log.readText(), log.readText())
        assertTrue(installer.exists(), "the installer was removed")
    }
}
