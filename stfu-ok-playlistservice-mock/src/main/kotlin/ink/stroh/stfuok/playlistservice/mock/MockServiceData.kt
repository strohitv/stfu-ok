package ink.stroh.stfuok.playlistservice.mock

import ink.stroh.stfuok.folders.ApplicationDataDirectory
import java.util.Properties

/**
 * CS7a3 P4, P5 (DEC Q392 a): the mock service keeps its own instance folder, "stfu-ok-playlistservice-mock" beside the
 * real "stfu-ok-playlistservice" (database, token file, log, settings, lock), and starts without Google client data
 * (made-up ones, never used: no call goes to Google). Whatever is given as for the real service (argument, system
 * property, environment) wins. Set as system properties before Spring reads them.
 */
object MockServiceData {
    const val FOLDER = "stfu-ok-playlistservice-mock"
    private const val FOLDER_PROPERTY = "stfuok.playlistservice.folder"
    private const val CLIENT_ID = "STFUOK_GOOGLE_CLIENT_ID"
    private const val CLIENT_SECRET = "STFUOK_GOOGLE_CLIENT_SECRET"
    private const val CLIENT_FILE = "stfuok.playlistservice.google.client-file"

    fun prepare(args: Array<String>, properties: Properties, env: Map<String, String>, osName: String, home: String) {
        fun given(name: String) = args.any { it.startsWith("--$name=") } || properties.getProperty(name) != null ||
            env[name] != null || env[name.uppercase().replace('.', '_').replace('-', '_')] != null
        if (!given(FOLDER_PROPERTY)) {
            properties.setProperty(FOLDER_PROPERTY, ApplicationDataDirectory.of(osName, home, env).resolve(FOLDER).toString())
        }
        if (!given(CLIENT_ID) && !given(CLIENT_SECRET) && !given(CLIENT_FILE)) {
            properties.setProperty(CLIENT_ID, "stfu-ok-mock-client")
            properties.setProperty(CLIENT_SECRET, "stfu-ok-mock-secret")
        }
    }
}
