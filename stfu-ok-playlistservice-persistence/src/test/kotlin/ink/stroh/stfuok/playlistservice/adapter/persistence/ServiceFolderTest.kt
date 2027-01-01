package ink.stroh.stfuok.playlistservice.adapter.persistence

import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/** PS3 P4, DEC Q298, Q311: the service's instance folder in the running user's application data directory. */
class ServiceFolderTest {

    @Test
    fun theFolderLivesInTheApplicationDataDirectoryOfEachOperatingSystem() {
        assertEquals(
            listOf(
                Path.of("C:/Users/me/AppData/Roaming", "stfu-ok-playlistservice"),
                Path.of("C:/Users/me", "AppData", "Roaming", "stfu-ok-playlistservice"),
                Path.of("/Users/me/Library/Application Support", "stfu-ok-playlistservice"),
                Path.of("/home/me/.data", "stfu-ok-playlistservice"),
                Path.of("/home/me/.local/share", "stfu-ok-playlistservice"),
            ),
            listOf(
                ServiceFolder.of(noProperty, "Windows 11", "C:/Users/me", mapOf("APPDATA" to "C:/Users/me/AppData/Roaming")),
                ServiceFolder.of(noProperty, "Windows Server 2025", "C:/Users/me", emptyMap()),
                ServiceFolder.of(noProperty, "Mac OS X", "/Users/me", emptyMap()),
                ServiceFolder.of(noProperty, "Linux", "/home/me", mapOf("XDG_DATA_HOME" to "/home/me/.data")),
                ServiceFolder.of(noProperty, "Linux", "/home/me", emptyMap()),
            ),
        )
    }

    @Test
    fun thePropertyChoosesAnotherFolderAndABlankValueCountsAsMissing() {
        val properties = mapOf("stfuok.playlistservice.folder" to "/srv/playlistservice")

        assertEquals(Path.of("/srv/playlistservice"), ServiceFolder.of(properties::get, "Linux", "/home/me", emptyMap()))
        assertEquals(
            Path.of("/home/me/.local/share", "stfu-ok-playlistservice"),
            ServiceFolder.of(mapOf("stfuok.playlistservice.folder" to " ")::get, "Linux", "/home/me", emptyMap()),
        )
    }

    @Test
    fun theDatabaseFileLiesInTheFolder() {
        assertEquals(Path.of("/srv/playlistservice", "playlistservice.db"), ServiceFolder.databaseFile(Path.of("/srv/playlistservice")))
    }

    private val noProperty: (String) -> String? = { null }
}
