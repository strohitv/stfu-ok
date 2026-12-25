package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.folders.ApplicationDataDirectory
import java.nio.file.Files
import java.nio.file.Path
import java.util.Properties

/**
 * DEC Q314 (c): the playlist service on this computer, read from its instance folder (PS3, PS5): the folder the
 * settings name, else "stfu-ok-playlistservice" in the application data, the same as the service's default.
 */
object LocalService {
    const val FOLDER_NAME = "stfu-ok-playlistservice"
    const val SETTINGS_FILE = "playlistservice.properties"
    const val PORT_KEY = "stfu.playlistservice.server.port"
    const val DEFAULT_PORT = 45892

    fun folder(configured: Path?, osName: String, home: String, env: Map<String, String>): Path =
        configured ?: ApplicationDataDirectory.of(osName, home, env).resolve(FOLDER_NAME)

    /** The settings file of the service (DEC Q309), empty when there is none. */
    fun settings(folder: Path): Properties = Properties().apply {
        val file = folder.resolve(SETTINGS_FILE)
        if (Files.isRegularFile(file)) Files.newBufferedReader(file).use(::load)
    }

    /** The HTTPS port from the file; a port given only as start argument or environment variable is not seen (Q314). */
    fun port(folder: Path): Int = settings(folder).getProperty(PORT_KEY)?.trim()?.toIntOrNull() ?: DEFAULT_PORT
}
