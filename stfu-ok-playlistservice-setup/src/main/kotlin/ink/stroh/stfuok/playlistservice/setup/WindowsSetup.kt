package ink.stroh.stfuok.playlistservice.setup

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path

/**
 * DEC Q304, Q310: the Task Scheduler on Windows. The user service is a task at log-on of [user]; the system service a
 * task at system start (PS9b). The task XML goes through a file in [temp] (schtasks /XML).
 */
class WindowsSetup(
    private val user: String,
    private val temp: Path,
    private val runner: CommandRunner,
    private val exists: (String) -> Boolean = fileExists,
) : ServiceSetup {
    override fun state(): SetupState {
        val query = runner.run(listOf("schtasks", "/Query", "/TN", Definitions.TASK, "/XML"), null)
        if (query.exitCode != 0) return SetupState(SetupKind.NONE)
        val kind = if ("<BootTrigger>" in query.output) SetupKind.SYSTEM else SetupKind.USER
        return SetupState(kind, stale(javaAndJar(query.output), exists))
    }

    override fun setUpUser(command: ServiceCommand): Result<Unit> = create(Definitions.windowsLogonTask(command, user)).mapCatching { start().getOrThrow() }

    internal fun create(xml: String, prefix: List<String> = emptyList()): Result<Unit> {
        val file = Files.createTempFile(temp, "stfu-ok-playlistservice", ".xml")
        return try {
            Files.write(file, xml.toByteArray(StandardCharsets.UTF_16))
            runner.checked(prefix + listOf("schtasks", "/Create", "/TN", Definitions.TASK, "/XML", file.toString(), "/F"))
        } finally {
            Files.deleteIfExists(file)
        }
    }

    override fun removeUser(): Result<Unit> {
        stop()
        return runner.checked(listOf("schtasks", "/Delete", "/TN", Definitions.TASK, "/F"))
    }

    override fun start() = runner.checked(listOf("schtasks", "/Run", "/TN", Definitions.TASK))

    override fun stop() = runner.checked(listOf("schtasks", "/End", "/TN", Definitions.TASK))

    private fun javaAndJar(xml: String): Pair<String, String>? {
        val java = Regex("<Command>(.*?)</Command>").find(xml)?.groupValues?.get(1)?.let(::unxml) ?: return null
        val arguments = Regex("<Arguments>(.*?)</Arguments>").find(xml)?.groupValues?.get(1)?.let(::unxml) ?: return null
        val jar = Regex("-jar\\s+(\"((?:[^\"]|\"\")*)\"|\\S+)").find(arguments)?.let { it.groupValues[2].ifEmpty { it.groupValues[1] }.replace("\"\"", "\"") } ?: return null
        return java to jar
    }
}
