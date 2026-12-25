package ink.stroh.stfuok.playlistservice.control

import java.nio.file.Files
import java.nio.file.Path

/**
 * DEC Q319 (a): "Mit der Anmeldung starten" (off by default), per OS. The state is the file itself, so the setting
 * always shows what the system will do. The packages (G) will replace the command with their launcher.
 */
interface Autostart {
    fun isOn(): Boolean

    fun switchOn(command: List<String>)

    fun switchOff()

    /** Linux and other freedesktop systems: an XDG autostart entry (~/.config/autostart). */
    class Xdg(private val file: Path) : Autostart {
        override fun isOn() = Files.exists(file)

        override fun switchOn(command: List<String>) {
            Files.createDirectories(file.parent)
            Files.writeString(
                file,
                listOf(
                    "[Desktop Entry]", "Type=Application", "Name=$NAME", "Exec=${command.joinToString(" ") { quoted(it) }}",
                    "X-GNOME-Autostart-enabled=true",
                ).joinToString("\n", postfix = "\n"),
            )
        }

        override fun switchOff() {
            Files.deleteIfExists(file)
        }

        /** The Exec key's quoting (Desktop Entry Specification): arguments with blanks in double quotes. */
        private fun quoted(argument: String) =
            if (argument.any { it.isWhitespace() || it == '"' }) "\"" + argument.replace("\\", "\\\\").replace("\"", "\\\"") + "\"" else argument
    }

    companion object {
        const val NAME = "STFU-OK Playlistservice"
        const val ID = "stfu-ok-playlistservice-control"

        fun of(osName: String, home: Path, env: Map<String, String>): Autostart {
            val config = env["XDG_CONFIG_HOME"]?.takeIf { it.isNotBlank() }?.let(Path::of) ?: home.resolve(".config")
            return Xdg(config.resolve("autostart").resolve("$ID.desktop"))
        }
    }
}
