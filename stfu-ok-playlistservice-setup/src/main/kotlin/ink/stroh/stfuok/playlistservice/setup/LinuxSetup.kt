package ink.stroh.stfuok.playlistservice.setup

import java.nio.file.Files
import java.nio.file.Path

/**
 * DEC Q304, Q310: systemd on Linux. The user service lives in [config]/systemd/user and runs with the user's session
 * (without a login only with lingering, item 6); the system service in [etc]/systemd/system (PS9b).
 */
class LinuxSetup(
    private val config: Path,
    private val etc: Path,
    private val user: String,
    private val runner: CommandRunner,
    private val exists: (String) -> Boolean = fileExists,
    /** DEC Q310 (a): with a desktop the polkit dialog (pkexec), in a terminal without one sudo. */
    private val desktop: Boolean = true,
) : ServiceSetup {
    private val userUnit = config.resolve("systemd/user").resolve(Definitions.UNIT)
    private val systemUnit = etc.resolve("systemd/system").resolve(Definitions.UNIT)

    override fun state(): SetupState = when {
        Files.exists(systemUnit) -> SetupState(SetupKind.SYSTEM, stale(execStart(systemUnit), exists))
        Files.exists(userUnit) -> SetupState(SetupKind.USER, stale(execStart(userUnit), exists))
        else -> SetupState(SetupKind.NONE)
    }

    override fun setUpUser(command: ServiceCommand): Result<Unit> = writeThen(userUnit, Definitions.systemdUser(command)) {
        runner.checked(listOf("systemctl", "--user", "daemon-reload"))
            .mapCatching { runner.checked(listOf("systemctl", "--user", "enable", "--now", Definitions.UNIT)).getOrThrow() }
    }.onFailure { runner.run(listOf("systemctl", "--user", "daemon-reload"), null) } // the removed unit is forgotten too

    override fun removeUser(): Result<Unit> {
        runner.run(listOf("systemctl", "--user", "disable", "--now", Definitions.UNIT), null)
        Files.deleteIfExists(userUnit)
        return runner.checked(listOf("systemctl", "--user", "daemon-reload"))
    }

    override fun start() =
        if (state().kind == SetupKind.SYSTEM) admin(listOf("systemctl", "start", Definitions.UNIT)) else runner.checked(listOf("systemctl", "--user", "start", Definitions.UNIT))

    override fun stop() =
        if (state().kind == SetupKind.SYSTEM) admin(listOf("systemctl", "stop", Definitions.UNIT)) else runner.checked(listOf("systemctl", "--user", "stop", Definitions.UNIT))

    /** Item 26: one admin prompt writes the unit (on standard input) and enables it. */
    override fun setUpSystem(command: ServiceCommand): Result<Unit> = admin(
        listOf("sh", "-c", "cat > ${quoted(systemUnit)} && systemctl daemon-reload && systemctl enable --now ${Definitions.UNIT}"),
        Definitions.systemdSystem(command, user),
    )

    override fun removeSystem(): Result<Unit> =
        admin(listOf("sh", "-c", "systemctl disable --now ${Definitions.UNIT}; rm -f ${quoted(systemUnit)} && systemctl daemon-reload"))

    /** pkexec answers 126 when the dialog was refused or dismissed, 127 when not authorized. */
    private fun admin(command: List<String>, input: String? = null): Result<Unit> {
        val result = runner.run(listOf(if (desktop) "pkexec" else "sudo") + command, input)
        return when {
            result.exitCode == 0 -> Result.success(Unit)
            desktop && result.exitCode in setOf(126, 127) -> Result.failure(AdminRefused(result.output))
            !desktop && "incorrect password" in result.output.lowercase() -> Result.failure(AdminRefused(result.output))
            else -> Result.failure(SetupException(result.output.ifBlank { "exit ${result.exitCode}" }))
        }
    }

    private fun quoted(path: Path) = "'" + path.toString().replace("'", "'\\''") + "'"

    /** DEC Q304: a user service runs without a login only with lingering; loginctl may need an admin (pkexec). */
    fun enableLinger(): Result<Unit> {
        val direct = runner.run(listOf("loginctl", "enable-linger", user), null)
        if (direct.exitCode == 0) return Result.success(Unit)
        return runner.checked(listOf("pkexec", "loginctl", "enable-linger", user))
    }

    /** Java and JAR of the unit's ExecStart (the first argument and the one after -jar). */
    private fun execStart(unit: Path): Pair<String, String>? {
        val line = Files.readAllLines(unit).firstOrNull { it.startsWith("ExecStart=") }?.removePrefix("ExecStart=") ?: return null
        val arguments = systemdArguments(line)
        val jar = arguments.getOrNull(arguments.indexOf("-jar") + 1) ?: return null
        return arguments.first() to jar
    }

    /** The reverse of [Definitions.systemdLine]. */
    private fun systemdArguments(line: String): List<String> {
        val arguments = mutableListOf<String>()
        val current = StringBuilder()
        var quoted = false
        var index = 0
        while (index < line.length) {
            val char = line[index]
            when {
                quoted && char == '\\' && index + 1 < line.length -> current.append(line[++index])
                char == '"' -> quoted = !quoted
                !quoted && char.isWhitespace() -> if (current.isNotEmpty()) arguments += current.toString().also { current.clear() }
                else -> current.append(char)
            }
            index++
        }
        if (current.isNotEmpty()) arguments += current.toString()
        return arguments.map { it.replace("%%", "%") }
    }
}
