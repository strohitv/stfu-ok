package ink.stroh.stfuok.adapter.system

import java.io.IOException
import java.util.concurrent.TimeUnit

/** What a program printed (standard output and error together) and its exit code. */
data class CommandResult(val exitCode: Int, val output: String)

/** Runs a system program and waits for it; throws IOException when it cannot start. */
fun interface CommandRunner {
    fun run(command: List<String>): CommandResult
}

/** Runs the program with ProcessBuilder; one that takes longer than [timeoutSeconds] is ended and fails. */
class ProcessCommandRunner(private val timeoutSeconds: Long = 30) : CommandRunner {
    override fun run(command: List<String>): CommandResult {
        val process = ProcessBuilder(command).redirectErrorStream(true).start()
        process.outputStream.close()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        if (!process.waitFor(timeoutSeconds, TimeUnit.SECONDS)) {
            process.destroyForcibly()
            throw IOException("${command.first()} did not end within $timeoutSeconds s")
        }
        return CommandResult(process.exitValue(), output.trim())
    }
}
