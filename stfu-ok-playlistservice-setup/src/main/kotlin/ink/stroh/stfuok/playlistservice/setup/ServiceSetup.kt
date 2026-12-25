package ink.stroh.stfuok.playlistservice.setup

import java.nio.file.Files
import java.nio.file.Path

/** Runs a command of the system (systemctl, launchctl, schtasks, pkexec ...); tests record them. */
fun interface CommandRunner {
    fun run(command: List<String>, input: String?): CommandResult
}

data class CommandResult(val exitCode: Int, val output: String)

/** The real runner: the command's output (standard output and error) and its exit code. */
object ProcessRunner : CommandRunner {
    override fun run(command: List<String>, input: String?): CommandResult {
        val process = ProcessBuilder(command).redirectErrorStream(true).start()
        input?.let { text -> process.outputStream.use { it.write(text.toByteArray()) } } ?: process.outputStream.close()
        val output = process.inputStream.bufferedReader().readText()
        return CommandResult(process.waitFor(), output.trim())
    }
}

enum class SetupKind { NONE, USER, SYSTEM }

/** [stale]: the Java or the JAR the definition starts no longer exists (DEC Q329): "Einrichtung erneuern". */
data class SetupState(val kind: SetupKind, val stale: Boolean = false)

/** A command failed; [message] is its output. */
class SetupException(message: String) : RuntimeException(message)

/** PS9 (DEC Q304, Q310): setting the service up with the service manager of this system. */
interface ServiceSetup {
    fun state(): SetupState

    fun setUpUser(command: ServiceCommand): Result<Unit>

    fun removeUser(): Result<Unit>

    /** Starts and stops the set-up service through its manager (item 12). */
    fun start(): Result<Unit>

    fun stop(): Result<Unit>

    companion object {
        /** The setup of the computer this program runs on, for the running user. */
        fun forThisComputer(): ServiceSetup? = of(
            System.getProperty("os.name"), Path.of(System.getProperty("user.home")), System.getenv(), System.getProperty("user.name"),
            runCatching { com.sun.security.auth.module.UnixSystem().uid.toInt() }.getOrNull(),
        )

        /** The setup for this system, or null where the guide applies (DEC Q304: no systemd, FreeBSD, containers). */
        fun of(osName: String, home: Path, env: Map<String, String>, user: String, uid: Int?, runner: CommandRunner = ProcessRunner): ServiceSetup? {
            val os = osName.lowercase()
            return when {
                os.startsWith("windows") -> WindowsSetup(env["USERDOMAIN"]?.let { "$it\\$user" } ?: user, Path.of(System.getProperty("java.io.tmpdir")), runner)
                os.startsWith("mac") -> MacSetup(home, Path.of("/"), uid ?: 0, runner)
                Files.isDirectory(Path.of("/run/systemd/system")) -> {
                    val config = env["XDG_CONFIG_HOME"]?.takeIf { it.isNotBlank() }?.let(Path::of) ?: home.resolve(".config")
                    LinuxSetup(config, Path.of("/etc"), user, runner)
                }
                else -> null
            }
        }
    }
}

/** Runs [command]; a failure gives its output. */
internal fun CommandRunner.checked(command: List<String>, input: String? = null): Result<Unit> {
    val result = run(command, input)
    return if (result.exitCode == 0) Result.success(Unit) else Result.failure(SetupException(result.output.ifBlank { "${command.first()} exit ${result.exitCode}" }))
}

/** Writes [text] to [file], runs [then]; when that fails the file is removed again (item 11). */
internal fun writeThen(file: Path, text: String, then: () -> Result<Unit>): Result<Unit> {
    Files.createDirectories(file.parent)
    Files.writeString(file, text)
    return then().onFailure { Files.deleteIfExists(file) }
}

/** Whether the Java and the JAR of a definition still exist (DEC Q329). */
internal fun stale(javaAndJar: Pair<String, String>?, exists: (String) -> Boolean) =
    javaAndJar != null && !(exists(javaAndJar.first) && exists(javaAndJar.second))

internal val fileExists: (String) -> Boolean = { Files.exists(Path.of(it)) }
