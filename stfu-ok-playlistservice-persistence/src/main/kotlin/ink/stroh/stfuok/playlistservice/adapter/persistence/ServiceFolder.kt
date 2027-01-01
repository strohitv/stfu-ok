package ink.stroh.stfuok.playlistservice.adapter.persistence

import ink.stroh.stfuok.folders.ApplicationDataDirectory
import java.nio.file.Path

/**
 * The service's instance folder (PS3 P4, DEC Q298): "stfu-ok-playlistservice" in the running user's application
 * data directory, or the folder of the property [PROPERTY]. A system service run as the user who set it up finds the
 * same folder (DEC Q311). The database, the token file and the backups live in it.
 */
object ServiceFolder {
    const val NAME = "stfu-ok-playlistservice"
    const val PROPERTY = "stfuok.playlistservice.folder"
    const val DATABASE_FILE = "playlistservice.db"

    /** [property] reads the configuration (command line, environment, files); a blank value counts as missing. */
    fun of(property: (String) -> String?, osName: String, home: String, env: Map<String, String>): Path =
        property(PROPERTY)?.takeIf { it.isNotBlank() }?.let { Path.of(it.trim()) }
            ?: ApplicationDataDirectory.of(osName, home, env).resolve(NAME)

    fun databaseFile(folder: Path): Path = folder.resolve(DATABASE_FILE)
}
