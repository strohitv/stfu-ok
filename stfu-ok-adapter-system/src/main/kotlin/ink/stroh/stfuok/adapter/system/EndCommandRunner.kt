package ink.stroh.stfuok.adapter.system

import ink.stroh.stfuok.core.port.outbound.EndActionResult
import ink.stroh.stfuok.core.port.outbound.EndCommand
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.time.Clock
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** Starts a command line or script end action (DEC I1, I8); Done means started. */
fun interface EndCommandStarter {
    fun start(command: EndCommand, toLogFile: Boolean): EndActionResult
}

/**
 * Starts command lines and scripts on [osName] in the [home] folder with empty input (DEC Q115-Q117, Q121, I5-I7) and
 * does not wait. Normally a daemon thread reads the output and logs the exit code with the last 20 lines when the
 * command ends (INFO for 0, else WARNING). With [toLogFile] (the app closes next) the output goes to
 * end-action-<UTC time>.log in [logs] instead, and the file name is logged. The command line itself is never logged,
 * as it may hold a password.
 */
class EndCommandRunner(
    osName: String,
    private val home: Path,
    /** Where the output goes when the app closes (DEC I7). */
    val logs: Path,
    private val clock: Clock = Clock.systemUTC(),
    private val log: System.Logger = System.getLogger(EndCommandRunner::class.java.name),
    isExecutable: (String) -> Boolean = { Files.isExecutable(Path.of(it)) },
) : EndCommandStarter {
    private val windows = osName.lowercase().startsWith("windows")
    private val lines = EndCommandLines(osName, isExecutable)

    override fun start(command: EndCommand, toLogFile: Boolean): EndActionResult {
        if (command is EndCommand.Script && !Files.isRegularFile(Path.of(command.path))) {
            return EndActionResult.Failed("the script ${command.path} is gone")
        }
        val program = when (val built = lines.of(command)) {
            is EndCommandLines.Built.Unsupported -> return EndActionResult.Failed(built.reason)
            is EndCommandLines.Built.Ready -> built.command
        }
        val name = when (command) {
            is EndCommand.CommandLine -> "command line"
            is EndCommand.Script -> command.path
        }
        val builder = ProcessBuilder(program).directory(home.toFile()).redirectInput(ProcessBuilder.Redirect.from(nullDevice())).redirectErrorStream(true)
        return try {
            if (toLogFile) startIntoFile(builder, name) else startAndFollow(builder, name)
            EndActionResult.Done
        } catch (e: IOException) {
            EndActionResult.Failed("$name cannot start: ${e.message}")
        }
    }

    private fun startIntoFile(builder: ProcessBuilder, name: String) {
        Files.createDirectories(logs)
        val file = logs.resolve("end-action-${FILE_TIME.format(clock.instant())}.log")
        builder.redirectOutput(ProcessBuilder.Redirect.appendTo(file.toFile())).start()
        log.log(System.Logger.Level.INFO, "Started the end action {0}; its output goes to {1}", name, file)
    }

    private fun startAndFollow(builder: ProcessBuilder, name: String) {
        val process = builder.start()
        Thread.ofPlatform().name("stfu-ok-end-action").daemon(true).start {
            val last = ArrayDeque<String>()
            process.inputStream.bufferedReader().useLines { lines ->
                lines.forEach { line ->
                    last.addLast(line)
                    if (last.size > LAST_LINES) last.removeFirst()
                }
            }
            val code = process.waitFor()
            val level = if (code == 0) System.Logger.Level.INFO else System.Logger.Level.WARNING
            log.log(level, "End action {0} ended with {1}; last output:\n{2}", name, code.toString(), last.joinToString("\n"))
        }
    }

    private fun nullDevice() = File(if (windows) "NUL" else "/dev/null")

    private companion object {
        const val LAST_LINES = 20
        val FILE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC)
    }
}
