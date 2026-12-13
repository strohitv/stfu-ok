package ink.stroh.stfuok.adapter.system

import ink.stroh.stfuok.core.port.outbound.EndCommand

/**
 * The program and arguments of a command line or script end action on [osName] (DEC Q115, Q116, I5): a command line
 * through the OS shell; on Windows .bat and .cmd through cmd.exe, .ps1 through PowerShell, nothing else; on macOS
 * and Linux a file that [isExecutable] runs directly, any other through /bin/sh.
 */
class EndCommandLines(osName: String, private val isExecutable: (String) -> Boolean) {
    private val windows = osName.lowercase().startsWith("windows")

    sealed interface Built {
        data class Ready(val command: List<String>) : Built

        data class Unsupported(val reason: String) : Built
    }

    fun of(command: EndCommand): Built = when (command) {
        is EndCommand.CommandLine -> Built.Ready(if (windows) listOf("cmd.exe", "/c", command.text) else listOf("/bin/sh", "-c", command.text))
        is EndCommand.Script -> if (windows) windowsScript(command.path) else unixScript(command.path)
    }

    private fun windowsScript(path: String): Built = when (path.substringAfterLast('\\').substringAfterLast('.', "").lowercase()) {
        "bat", "cmd" -> Built.Ready(listOf("cmd.exe", "/c", path))
        "ps1" -> Built.Ready(listOf("powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File", path))
        else -> Built.Unsupported("$path: only .bat, .cmd and .ps1 scripts run on Windows")
    }

    private fun unixScript(path: String): Built = Built.Ready(if (isExecutable(path)) listOf(path) else listOf("/bin/sh", path))
}
