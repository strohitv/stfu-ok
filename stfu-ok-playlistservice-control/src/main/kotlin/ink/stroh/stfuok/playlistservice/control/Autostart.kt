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

    /** macOS: a LaunchAgent in ~/Library/LaunchAgents with RunAtLoad; launchd reads it at the next login. */
    class LaunchAgent(private val file: Path) : Autostart {
        override fun isOn() = Files.exists(file)

        override fun switchOn(command: List<String>) {
            Files.createDirectories(file.parent)
            val arguments = command.joinToString("\n") { "        <string>${xml(it)}</string>" }
            Files.writeString(
                file,
                """
                |<?xml version="1.0" encoding="UTF-8"?>
                |<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
                |<plist version="1.0">
                |<dict>
                |    <key>Label</key>
                |    <string>$LABEL</string>
                |    <key>ProgramArguments</key>
                |    <array>
                |$arguments
                |    </array>
                |    <key>RunAtLoad</key>
                |    <true/>
                |</dict>
                |</plist>
                |""".trimMargin(),
            )
        }

        override fun switchOff() {
            Files.deleteIfExists(file)
        }

        private fun xml(text: String) = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    }

    /**
     * Windows: a shortcut in the user's Startup folder. Java cannot write .lnk files, so PowerShell's WScript.Shell
     * creates it through [run]; removing it is a file delete.
     */
    class StartupShortcut(private val link: Path, private val run: (List<String>) -> Unit) : Autostart {
        override fun isOn() = Files.exists(link)

        override fun switchOn(command: List<String>) {
            Files.createDirectories(link.parent)
            val arguments = command.drop(1).joinToString(" ") { if (it.any(Char::isWhitespace)) "\"$it\"" else it }
            val script = "\$s = (New-Object -ComObject WScript.Shell).CreateShortcut('${single(link.toString())}'); " +
                "\$s.TargetPath = '${single(command.first())}'; \$s.Arguments = '${single(arguments)}'; \$s.Save()"
            run(listOf("powershell.exe", "-NoProfile", "-NonInteractive", "-Command", script))
        }

        override fun switchOff() {
            Files.deleteIfExists(link)
        }

        /** A PowerShell single-quoted string doubles its single quotes. */
        private fun single(text: String) = text.replace("'", "''")
    }

    companion object {
        const val NAME = "STFU-OK Playlistservice"
        const val ID = "stfu-ok-playlistservice-control"
        const val LABEL = "ink.stroh.$ID"

        /** Started with the login, the program stays in the tray until the user opens its window. */
        const val HIDDEN = "--stfuok.control.hidden"

        fun startsHidden(args: Array<String>) = HIDDEN in args

        /**
         * The running Java (javaw.exe on Windows: no console window) with the program's JAR; null when the program
         * does not run from a JAR (tests, the IDE), so the setting cannot be switched on.
         */
        fun command(osName: String, javaHome: Path, ownJar: Path?): List<String>? {
            val jar = ownJar ?: return null
            val java = javaHome.resolve("bin").resolve(if (osName.lowercase().startsWith("windows")) "javaw.exe" else "java")
            return listOf(java.toString(), "-jar", jar.toString(), HIDDEN)
        }

        fun of(
            osName: String,
            home: Path,
            env: Map<String, String>,
            run: (List<String>) -> Unit = { ProcessBuilder(it).redirectErrorStream(true).start().waitFor() },
        ): Autostart {
            val os = osName.lowercase()
            return when {
                os.startsWith("windows") -> {
                    val appData = env["APPDATA"]?.takeIf { it.isNotBlank() }?.let(Path::of) ?: home.resolve("AppData").resolve("Roaming")
                    StartupShortcut(appData.resolve("Microsoft/Windows/Start Menu/Programs/Startup").resolve("$NAME.lnk"), run)
                }
                os.startsWith("mac") -> LaunchAgent(home.resolve("Library/LaunchAgents").resolve("$LABEL.plist"))
                else -> {
                    val config = env["XDG_CONFIG_HOME"]?.takeIf { it.isNotBlank() }?.let(Path::of) ?: home.resolve(".config")
                    Xdg(config.resolve("autostart").resolve("$ID.desktop"))
                }
            }
        }
    }
}
