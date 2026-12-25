package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.folders.ApplicationDataDirectory
import java.nio.file.Path

/**
 * DEC Q314 (c): the playlist service on this computer, read from its instance folder (PS3, PS5): the folder the
 * settings name, else "stfu-ok-playlistservice" in the application data, the same as the service's default.
 */
object LocalService {
    const val FOLDER_NAME = "stfu-ok-playlistservice"

    fun folder(configured: Path?, osName: String, home: String, env: Map<String, String>): Path =
        configured ?: ApplicationDataDirectory.of(osName, home, env).resolve(FOLDER_NAME)
}
