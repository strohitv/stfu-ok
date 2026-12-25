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
        val system = runner.run(listOf("schtasks", "/Query", "/TN", Definitions.SYSTEM_TASK, "/XML"), null)
        if (system.exitCode == 0 && "<BootTrigger>" in system.output) return SetupState(SetupKind.SYSTEM, stale(javaAndJar(system.output), exists))
        val query = runner.run(listOf("schtasks", "/Query", "/TN", Definitions.TASK, "/XML"), null)
        if (query.exitCode != 0) return SetupState(SetupKind.NONE)
        return SetupState(SetupKind.USER, stale(javaAndJar(query.output), exists))
    }

    override fun setUpUser(command: ServiceCommand): Result<Unit> = create(Definitions.windowsLogonTask(command, user))
        .mapCatching { runner.checked(listOf("schtasks", "/Run", "/TN", Definitions.TASK)).getOrThrow() }

    internal fun create(xml: String): Result<Unit> = withXml(xml) { file ->
        runner.checked(listOf("schtasks", "/Create", "/TN", Definitions.TASK, "/XML", file.toString(), "/F"))
    }

    private fun withXml(xml: String, use: (Path) -> Result<Unit>): Result<Unit> {
        val file = Files.createTempFile(temp, "stfu-ok-playlistservice", ".xml")
        return try {
            Files.write(file, xml.toByteArray(StandardCharsets.UTF_16))
            use(file)
        } finally {
            Files.deleteIfExists(file)
        }
    }

    /** Item 28: an elevated schtasks (the UAC prompt) creates the task at system start. */
    override fun setUpSystem(command: ServiceCommand): Result<Unit> = withXml(Definitions.windowsBootTask(command, user)) { file ->
        admin("/Create /TN \"${Definitions.SYSTEM_TASK}\" /XML \"$file\" /F")
    }.mapCatching { admin("/Run /TN \"${Definitions.SYSTEM_TASK}\"").getOrThrow() }

    override fun removeSystem(): Result<Unit> {
        admin("/End /TN \"${Definitions.SYSTEM_TASK}\"")
        return admin("/Delete /TN \"${Definitions.SYSTEM_TASK}\" /F")
    }

    /** DEC Q310 (a): schtasks through an elevated PowerShell; a refused UAC prompt ends with "canceled by the user". */
    private fun admin(arguments: String): Result<Unit> {
        val script = "\$p = Start-Process schtasks -Verb RunAs -Wait -PassThru -WindowStyle Hidden -ArgumentList '${arguments.replace("'", "''")}'; exit \$p.ExitCode"
        val result = runner.run(listOf("powershell.exe", "-NoProfile", "-NonInteractive", "-Command", script), null)
        return when {
            result.exitCode == 0 -> Result.success(Unit)
            "canceled by the user" in result.output || "abgebrochen" in result.output -> Result.failure(AdminRefused(result.output))
            else -> Result.failure(SetupException(result.output.ifBlank { "schtasks exit ${result.exitCode}" }))
        }
    }

    override fun removeUser(): Result<Unit> {
        stop()
        return runner.checked(listOf("schtasks", "/Delete", "/TN", Definitions.TASK, "/F"))
    }

    override fun start() =
        if (state().kind == SetupKind.SYSTEM) admin("/Run /TN \"${Definitions.SYSTEM_TASK}\"") else runner.checked(listOf("schtasks", "/Run", "/TN", Definitions.TASK))

    override fun stop() =
        if (state().kind == SetupKind.SYSTEM) admin("/End /TN \"${Definitions.SYSTEM_TASK}\"") else runner.checked(listOf("schtasks", "/End", "/TN", Definitions.TASK))

    private fun javaAndJar(xml: String): Pair<String, String>? {
        val java = Regex("<Command>(.*?)</Command>").find(xml)?.groupValues?.get(1)?.let(::unxml) ?: return null
        val arguments = Regex("<Arguments>(.*?)</Arguments>").find(xml)?.groupValues?.get(1)?.let(::unxml) ?: return null
        val jar = Regex("-jar\\s+(\"((?:[^\"]|\"\")*)\"|\\S+)").find(arguments)?.let { it.groupValues[2].ifEmpty { it.groupValues[1] }.replace("\"\"", "\"") } ?: return null
        return java to jar
    }
}
