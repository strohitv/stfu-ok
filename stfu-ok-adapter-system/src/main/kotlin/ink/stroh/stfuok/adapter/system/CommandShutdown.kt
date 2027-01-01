package ink.stroh.stfuok.adapter.system

import ink.stroh.stfuok.core.port.outbound.EndActionResult
import java.io.IOException

/**
 * Shuts down through a system program that needs no elevated rights (DEC H3, H4); the app's own 60 s wait came
 * before (DEC Q47b), so the program acts at once.
 */
class CommandShutdown(val command: List<String>, private val runner: CommandRunner = ProcessCommandRunner()) : Shutdown {

    override fun shutDown(): EndActionResult {
        val program = command.first().substringAfterLast('/').substringAfterLast('\\').removeSuffix(".exe")
        val result = try {
            runner.run(command)
        } catch (e: IOException) {
            return EndActionResult.Failed("$program cannot run: ${e.message}")
        }
        return if (result.exitCode == 0) EndActionResult.Done else EndActionResult.Failed("$program ended with ${result.exitCode}: ${result.output}")
    }

    companion object {
        /** Windows: standard users may shut down a desktop; no /f, so programs with unsaved work can refuse (DEC H3). */
        fun windows(systemRoot: String, runner: CommandRunner = ProcessCommandRunner()) =
            CommandShutdown(listOf("$systemRoot\\System32\\shutdown.exe", "/s", "/t", "0"), runner)

        /** macOS: an Apple event to System Events; macOS asks once for the Automation permission (DEC H4). */
        fun macOs(runner: CommandRunner = ProcessCommandRunner()) =
            CommandShutdown(listOf("/usr/bin/osascript", "-e", "tell application \"System Events\" to shut down"), runner)
    }
}
