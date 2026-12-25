package ink.stroh.stfuok.playlistservice.setup

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** PS9 items 1-4 (P2, P3): what each service manager is given; it starts the running Java with the running JAR. */
class DefinitionsTest {
    private val command = ServiceCommand("/jdk/bin/java", "/opt/stfu/stfu-ok-playlistservice.jar", "/home/u/.local/share/stfu-ok-playlistservice")

    @Test
    fun theCommandStartsTheJarWithItsFolderAndTheManagedFlag() {
        assertEquals(
            listOf("/jdk/bin/java", "-jar", "/opt/stfu/stfu-ok-playlistservice.jar", "--stfu.playlistservice.folder=/home/u/.local/share/stfu-ok-playlistservice", "--stfu.playlistservice.managed"),
            command.arguments,
        )
    }

    @Test
    fun linuxGetsASystemdUserUnitThatRestartsAfterAFailure() {
        val unit = Definitions.systemdUser(command).lines()

        assertTrue("[Unit]" in unit && "[Service]" in unit && "[Install]" in unit, "$unit")
        assertTrue(unit.any { it.startsWith("ExecStart=") && "-jar" in it && "--stfu.playlistservice.managed" in it }, "$unit")
        assertTrue("Restart=on-failure" in unit, "$unit")
        assertTrue("WantedBy=default.target" in unit, "$unit")
    }

    @Test
    fun macOsGetsALaunchAgentThatRunsAtLoadAndIsKeptAlive() {
        val plist = Definitions.launchAgent(command)

        assertTrue("<key>Label</key>\n    <string>ink.stroh.stfu-ok-playlistservice</string>" in plist, plist)
        assertTrue("<key>RunAtLoad</key>\n    <true/>" in plist, plist)
        assertTrue("<key>KeepAlive</key>\n    <dict>\n        <key>SuccessfulExit</key>\n        <false/>\n    </dict>" in plist, plist)
        assertTrue("<string>--stfu.playlistservice.managed</string>" in plist, plist)
    }

    @Test
    fun windowsGetsATaskAtLogOnThatRestartsAfterAFailureWithoutTimeLimit() {
        val xml = Definitions.windowsLogonTask(command, "PC\\marco")

        assertTrue("<LogonTrigger>" in xml && "<UserId>PC\\marco</UserId>" in xml, xml)
        assertTrue("<RestartOnFailure>" in xml, xml)
        assertTrue("<ExecutionTimeLimit>PT0S</ExecutionTimeLimit>" in xml, xml)
        assertTrue("<LogonType>InteractiveToken</LogonType>" in xml, xml)
    }

    @Test
    fun pathsWithBlanksQuotesAndPercentSignsAreWrittenSafelyInEachFormat() {
        val odd = ServiceCommand("/jdk/bin/java", "/opt/a b/\"q\"%1.jar", "/data/x & y")

        val unit = Definitions.systemdUser(odd).lines().single { it.startsWith("ExecStart=") }
        val plist = Definitions.launchAgent(odd)
        val xml = Definitions.windowsLogonTask(odd, "u")

        assertEquals("""ExecStart=/jdk/bin/java -jar "/opt/a b/\"q\"%%1.jar" "--stfu.playlistservice.folder=/data/x & y" --stfu.playlistservice.managed""", unit)
        assertTrue("<string>/opt/a b/&quot;q&quot;%1.jar</string>" in plist, plist)
        assertTrue("&quot;--stfu.playlistservice.folder=/data/x &amp; y&quot;" in xml, xml)
    }
}
