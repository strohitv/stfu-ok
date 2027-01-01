package ink.stroh.stfuok.adapter.persistence

import org.springframework.core.env.Environment
import ink.stroh.stfuok.folders.ApplicationDataDirectory
import java.nio.file.Path

/**
 * Where the SQLite file lives by default (spec/11, DEC Q72): "stfu-ok/stfu-ok.db" in the user's application data
 * directory, never next to the executable or in a temp folder. The property stfuok.database.file overrides it.
 */
object DatabaseLocation {
    const val FOLDER = "stfu-ok"
    const val FILE = "stfu-ok.db"

    fun defaultFile(osName: String, home: String, env: Map<String, String>): Path =
        ApplicationDataDirectory.of(osName, home, env).resolve(FOLDER).resolve(FILE)

    /** The database file of this run: stfuok.database.file when given, else [defaultFile] for this OS and user. */
    fun configuredFile(environment: Environment): Path =
        environment.getProperty("${DatabaseSettings.PREFIX}.file")?.takeIf { it.isNotBlank() }?.let(Path::of)
            ?: defaultFile(System.getProperty("os.name"), System.getProperty("user.home"), System.getenv())
}
