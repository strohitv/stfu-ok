package ink.stroh.stfuok.playlistservice.control

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q319 (a): "Mit der Anmeldung starten", per OS; switched off by default. */
class AutostartTest {
    @TempDir
    lateinit var home: Path

    private val command = listOf("/jdk/bin/java", "-jar", "/opt/stfu ok/control.jar", "--stfu.control.hidden")

    @Test
    fun linuxWritesAndRemovesAnXdgAutostartFile() {
        val autostart = Autostart.of("Linux", home, mapOf("XDG_CONFIG_HOME" to home.resolve("config").toString()))
        val before = autostart.isOn()

        autostart.switchOn(command)
        val file = home.resolve("config/autostart/stfu-ok-playlistservice-control.desktop")
        val content = Files.readString(file)
        val on = autostart.isOn()
        autostart.switchOff()

        assertEquals(listOf(false, true, false), listOf(before, on, autostart.isOn()))
        assertEquals(
            listOf("[Desktop Entry]", "Type=Application", "Name=STFU-OK Playlistservice", "Exec=/jdk/bin/java -jar \"/opt/stfu ok/control.jar\" --stfu.control.hidden", "X-GNOME-Autostart-enabled=true"),
            content.lines().filter { it.isNotBlank() },
        )
    }

    @Test
    fun macOsWritesALaunchAgentThatRunsAtLoad() {
        val autostart = Autostart.of("Mac OS X", home, emptyMap())

        autostart.switchOn(command)
        val file = home.resolve("Library/LaunchAgents/ink.stroh.stfu-ok-playlistservice-control.plist")
        val content = Files.readString(file)
        val on = autostart.isOn()
        autostart.switchOff()

        assertEquals(true to false, on to autostart.isOn())
        assertEquals(true, "<key>RunAtLoad</key>\n    <true/>" in content, content)
        assertEquals(true, "<string>/opt/stfu ok/control.jar</string>" in content, content)
        assertEquals(true, "<key>Label</key>\n    <string>ink.stroh.stfu-ok-playlistservice-control</string>" in content, content)
    }

    @Test
    fun windowsCreatesAShortcutInTheStartupFolderThroughPowerShell() {
        val ran = mutableListOf<List<String>>()
        val appData = home.resolve("AppData/Roaming")
        val autostart = Autostart.of("Windows 11", home, mapOf("APPDATA" to appData.toString())) { ran += it }
        val link = appData.resolve("Microsoft/Windows/Start Menu/Programs/Startup/STFU-OK Playlistservice.lnk")

        autostart.switchOn(listOf("C:\\jdk\\bin\\javaw.exe", "-jar", "C:\\stfu ok\\control.jar", "--stfu.control.hidden"))
        Files.createDirectories(link.parent)
        Files.writeString(link, "")
        val on = autostart.isOn()
        autostart.switchOff()

        assertEquals(true to false, on to autostart.isOn())
        val script = ran.single().last()
        assertEquals(listOf("powershell.exe", "-NoProfile", "-NonInteractive", "-Command"), ran.single().dropLast(1))
        assertEquals(true, "CreateShortcut('$link')" in script, script)
        assertEquals(true, "TargetPath = 'C:\\jdk\\bin\\javaw.exe'" in script, script)
        assertEquals(true, "Arguments = '-jar \"C:\\stfu ok\\control.jar\" --stfu.control.hidden'" in script, script)
    }
}
