package ink.stroh.stfuok.playlistservice.setup

import java.nio.file.Files
import java.nio.file.Path

/**
 * DEC Q304, Q310: launchd on macOS. The user service is a LaunchAgent in ~/Library/LaunchAgents, bootstrapped into
 * the user's GUI session [uid]; the system service a LaunchDaemon under [root]/Library/LaunchDaemons (PS9b).
 */
class MacSetup(
    private val home: Path,
    private val root: Path,
    private val uid: Int,
    private val runner: CommandRunner,
    private val exists: (String) -> Boolean = fileExists,
    private val user: String = System.getProperty("user.name"),
    private val temp: Path = Path.of(System.getProperty("java.io.tmpdir")),
) : ServiceSetup {
    private val agent = home.resolve("Library/LaunchAgents").resolve("${Definitions.LABEL}.plist")
    private val daemon = root.resolve("Library/LaunchDaemons").resolve("${Definitions.LABEL}.plist")

    override fun state(): SetupState = when {
        Files.exists(daemon) -> SetupState(SetupKind.SYSTEM, stale(programArguments(daemon), exists))
        Files.exists(agent) -> SetupState(SetupKind.USER, stale(programArguments(agent), exists))
        else -> SetupState(SetupKind.NONE)
    }

    override fun setUpUser(command: ServiceCommand): Result<Unit> = writeThen(agent, Definitions.launchAgent(command)) { start() }

    override fun removeUser(): Result<Unit> {
        stop()
        Files.deleteIfExists(agent)
        return Result.success(Unit)
    }

    override fun start() =
        if (state().kind == SetupKind.SYSTEM) admin("launchctl bootstrap system ${quoted(daemon)}")
        else runner.checked(listOf("launchctl", "bootstrap", "gui/$uid", agent.toString()))

    /** KeepAlive would start a killed agent again, so stopping takes it out of the session. */
    override fun stop() =
        if (state().kind == SetupKind.SYSTEM) admin("launchctl bootout system/${Definitions.LABEL}")
        else runner.checked(listOf("launchctl", "bootout", "gui/$uid/${Definitions.LABEL}"))

    /** Item 27: the plist goes through a temporary file; one password dialog copies it into place and loads it. */
    override fun setUpSystem(command: ServiceCommand): Result<Unit> {
        val file = Files.createTempFile(temp, "stfu-ok-playlistservice", ".plist")
        return try {
            Files.writeString(file, Definitions.launchDaemon(command, user))
            admin(
                "mkdir -p ${quoted(daemon.parent)} && cp ${quoted(file)} ${quoted(daemon)} && chown root:wheel ${quoted(daemon)} && " +
                    "chmod 644 ${quoted(daemon)} && launchctl bootstrap system ${quoted(daemon)}",
            )
        } finally {
            Files.deleteIfExists(file)
        }
    }

    override fun removeSystem(): Result<Unit> = admin("launchctl bootout system/${Definitions.LABEL}; rm -f ${quoted(daemon)}")

    /** DEC Q310 (a): the system's password dialog; "User canceled" (-128) when it was refused. */
    private fun admin(script: String): Result<Unit> {
        val apple = script.replace("\\", "\\\\").replace("\"", "\\\"")
        val result = runner.run(listOf("osascript", "-e", "do shell script \"$apple\" with administrator privileges"), null)
        return when {
            result.exitCode == 0 -> Result.success(Unit)
            "-128" in result.output -> Result.failure(AdminRefused(result.output))
            else -> Result.failure(SetupException(result.output.ifBlank { "exit ${result.exitCode}" }))
        }
    }

    private fun quoted(path: Path) = "'" + path.toString().replace("'", "'\\''") + "'"

    private fun programArguments(plist: Path): Pair<String, String>? {
        val strings = Regex("<string>(.*?)</string>").findAll(Files.readString(plist)).map { unxml(it.groupValues[1]) }.toList().drop(1)
        val jar = strings.getOrNull(strings.indexOf("-jar") + 1) ?: return null
        return strings.first() to jar
    }
}

internal fun unxml(text: String) = text.replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")
