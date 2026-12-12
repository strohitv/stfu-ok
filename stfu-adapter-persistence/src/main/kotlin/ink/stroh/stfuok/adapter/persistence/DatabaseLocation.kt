package ink.stroh.stfuok.adapter.persistence

import org.springframework.core.env.Environment
import java.nio.file.Path

/**
 * Where the SQLite file lives by default (spec/11, DEC Q72): "stfu-ok/stfu.db" in the user's application data
 * directory, never next to the executable or in a temp folder. The property stfu.database.file overrides it.
 */
object DatabaseLocation {
    const val FOLDER = "stfu-ok"
    const val FILE = "stfu.db"

    fun defaultFile(osName: String, home: String, env: Map<String, String>): Path {
        val os = osName.lowercase()
        val dataDirectory = when {
            os.startsWith("windows") -> env["APPDATA"]?.takeIf { it.isNotBlank() } ?: Path.of(home, "AppData", "Roaming").toString()
            os.startsWith("mac") -> Path.of(home, "Library", "Application Support").toString()
            else -> env["XDG_DATA_HOME"]?.takeIf { it.isNotBlank() } ?: Path.of(home, ".local", "share").toString()
        }
        return Path.of(dataDirectory, FOLDER, FILE)
    }

    /** The database file of this run: stfu.database.file when given, else [defaultFile] for this OS and user. */
    fun configuredFile(environment: Environment): Path =
        environment.getProperty("${DatabaseSettings.PREFIX}.file")?.takeIf { it.isNotBlank() }?.let(Path::of)
            ?: defaultFile(System.getProperty("os.name"), System.getProperty("user.home"), System.getenv())
}
