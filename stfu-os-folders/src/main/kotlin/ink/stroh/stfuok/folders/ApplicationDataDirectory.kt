package ink.stroh.stfuok.folders

import java.nio.file.Path

/**
 * The running user's application data directory (DEC Q72): %APPDATA% on Windows, ~/Library/Application Support on
 * macOS, else $XDG_DATA_HOME or ~/.local/share. Each program keeps its own folder in it.
 */
object ApplicationDataDirectory {
    fun of(osName: String, home: String, env: Map<String, String>): Path {
        val os = osName.lowercase()
        return when {
            os.startsWith("windows") -> env["APPDATA"]?.takeIf { it.isNotBlank() }?.let(Path::of) ?: Path.of(home, "AppData", "Roaming")
            os.startsWith("mac") -> Path.of(home, "Library", "Application Support")
            else -> env["XDG_DATA_HOME"]?.takeIf { it.isNotBlank() }?.let(Path::of) ?: Path.of(home, ".local", "share")
        }
    }
}
