package ink.stroh.stfuok.adapter.updater

import ink.stroh.stfuok.core.port.outbound.UpdateInstaller
import ink.stroh.stfuok.core.port.outbound.UpdateStepResult
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.time.Clock
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Hands a verified update to the helper of this OS and returns; the app must exit then (DEC Q64). Windows: the
 * PowerShell helper runs msiexec on the per-user .msi (Q127); macOS: the shell helper replaces the bundle with a
 * backup (Q128). Both wait for process [pid], restart the app and log to logs/updater-<UTC time>.log (Q130, J7). The
 * helper script is written to [folder] and started detached through [start]. Without the packaged launcher
 * ([appPath]) and on Linux the installation is updated by hand (J3, Q131).
 */
class HelperUpdateInstaller(
    private val platform: UpdatePlatform,
    private val appPath: String?,
    private val folder: Path,
    private val logs: Path,
    private val pid: Long = ProcessHandle.current().pid(),
    private val clock: Clock = Clock.systemUTC(),
    private val start: (List<String>) -> Unit = ::startDetached,
) : UpdateInstaller {

    override fun install(file: String): UpdateStepResult {
        val app = appPath ?: return byHand()
        val log = logs.resolve("updater-${FILE_TIME.format(clock.instant())}.log").toString()
        val command = when (platform.os) {
            "windows" -> listOf(
                "powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass", "-WindowStyle", "Hidden", "-File", script("update-windows.ps1"),
                "-AppPid", pid.toString(), "-Installer", file, "-App", app, "-Log", log, "-Msiexec", "msiexec.exe",
            )
            "macos" -> {
                val bundle = app.substringBeforeLast(".app/Contents/MacOS/", "").takeIf { it.isNotEmpty() }?.let { "$it.app" } ?: return byHand()
                listOf("/bin/sh", script("update-macos.sh"), pid.toString(), file, bundle, log, "/usr/bin/ditto", "/usr/bin/xattr", "/usr/bin/open")
            }
            else -> return byHand()
        }
        return try {
            start(command)
            UpdateStepResult.Done
        } catch (e: IOException) {
            UpdateStepResult.Failed("the update helper cannot start: ${e.message}")
        }
    }

    private fun byHand() = UpdateStepResult.Failed("this installation is updated by hand")

    /** Writes the helper resource [name] into [folder] and gives its path. */
    private fun script(name: String): String {
        Files.createDirectories(folder)
        val target = folder.resolve(name)
        HelperUpdateInstaller::class.java.getResourceAsStream(name)!!.use { Files.copy(it, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING) }
        return target.toString()
    }

    private companion object {
        val FILE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC)

        /** The helper outlives the app: no pipes to it, empty input. */
        fun startDetached(command: List<String>) {
            val nothing = File(if (System.getProperty("os.name").lowercase().startsWith("windows")) "NUL" else "/dev/null")
            ProcessBuilder(command).redirectInput(ProcessBuilder.Redirect.from(nothing))
                .redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD).start()
        }
    }
}
