package ink.stroh.stfuok.adapter.system

import ink.stroh.stfuok.adapter.system.EndCommandLines.Built
import ink.stroh.stfuok.core.port.outbound.EndCommand
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** The program and arguments for a command line or script per OS (DEC Q115, Q116, I5). */
class EndCommandLinesTest {
    private val executable = mutableSetOf<String>()
    private fun lines(os: String) = EndCommandLines(os) { it in executable }

    private fun ready(os: String, command: EndCommand) = assertIs<Built.Ready>(lines(os).of(command)).command

    @Test
    fun aCommandLineRunsThroughCmdOnWindows() {
        assertEquals(listOf("cmd.exe", "/c", "copy a.mp4 \"D:\\Sicherung\""), ready("Windows 11", EndCommand.CommandLine("copy a.mp4 \"D:\\Sicherung\"")))
    }

    @Test
    fun aCommandLineRunsThroughShOnLinuxAndMacOs() {
        listOf("Linux", "Mac OS X").forEach { os ->
            assertEquals(listOf("/bin/sh", "-c", "rsync -a ~/v backup: | tee x"), ready(os, EndCommand.CommandLine("rsync -a ~/v backup: | tee x")))
        }
    }

    @Test
    fun batchFilesRunThroughCmdOnWindowsWhateverTheCase() {
        listOf("C:\\Skripte\\nach dem Upload.bat", "C:\\Skripte\\ENDE.CMD").forEach { path ->
            assertEquals(listOf("cmd.exe", "/c", path), ready("Windows 11", EndCommand.Script(path)))
        }
    }

    @Test
    fun powerShellScriptsRunThroughPowerShellOnWindows() {
        assertEquals(
            listOf("powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File", "C:\\Skripte\\ende.ps1"),
            ready("Windows 11", EndCommand.Script("C:\\Skripte\\ende.ps1")),
        )
    }

    @Test
    fun anotherTypeOnWindowsIsNotSupported() {
        listOf("C:\\Skripte\\ende.txt", "C:\\Skripte\\ende").forEach { path ->
            val built = assertIs<Built.Unsupported>(lines("Windows 11").of(EndCommand.Script(path)))
            assertEquals("$path: only .bat, .cmd and .ps1 scripts run on Windows", built.reason)
        }
    }

    @Test
    fun anExecutableScriptRunsDirectlyOnLinuxAndMacOs() {
        executable += "/home/me/ende.sh"

        listOf("Linux", "Mac OS X").forEach { os -> assertEquals(listOf("/home/me/ende.sh"), ready(os, EndCommand.Script("/home/me/ende.sh"))) }
    }

    @Test
    fun anotherScriptRunsThroughShOnLinuxAndMacOs() {
        assertEquals(listOf("/bin/sh", "/home/me/ende.command"), ready("Mac OS X", EndCommand.Script("/home/me/ende.command")))
    }
}
