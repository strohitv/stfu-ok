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
}
