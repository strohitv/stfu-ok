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

    override fun start() = runner.checked(listOf("launchctl", "bootstrap", "gui/$uid", agent.toString()))

    /** KeepAlive would start a killed agent again, so stopping takes it out of the session. */
    override fun stop() = runner.checked(listOf("launchctl", "bootout", "gui/$uid/${Definitions.LABEL}"))

    private fun programArguments(plist: Path): Pair<String, String>? {
        val strings = Regex("<string>(.*?)</string>").findAll(Files.readString(plist)).map { unxml(it.groupValues[1]) }.toList().drop(1)
        val jar = strings.getOrNull(strings.indexOf("-jar") + 1) ?: return null
        return strings.first() to jar
    }
}

internal fun unxml(text: String) = text.replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")
