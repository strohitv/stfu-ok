package ink.stroh.stfuok.adapter.persistence

import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/** spec/11 "file location", DEC Q72. */
class DatabaseLocationTest {

    @Test
    fun theFileLivesInTheApplicationDataDirectoryOfEachOperatingSystem() {
        assertEquals(
            listOf(
                Path.of("C:/Users/me/AppData/Roaming", "stfu-ok", "stfu-ok.db"),
                Path.of("/home/me/.data", "stfu-ok", "stfu-ok.db"),
                Path.of("/home/me/.local/share", "stfu-ok", "stfu-ok.db"),
                Path.of("/Users/me/Library/Application Support", "stfu-ok", "stfu-ok.db"),
            ),
            listOf(
                DatabaseLocation.defaultFile("Windows 11", "C:/Users/me", mapOf("APPDATA" to "C:/Users/me/AppData/Roaming")),
                DatabaseLocation.defaultFile("Linux", "/home/me", mapOf("XDG_DATA_HOME" to "/home/me/.data")),
                DatabaseLocation.defaultFile("Linux", "/home/me", mapOf("XDG_DATA_HOME" to "")),
                DatabaseLocation.defaultFile("Mac OS X", "/Users/me", emptyMap()),
            ),
        )
    }


    @Test
    fun windowsWithoutAppDataFallsBackToTheRoamingFolderOfTheHomeDirectory() {
        assertEquals(
            Path.of("C:/Users/me", "AppData", "Roaming", "stfu-ok", "stfu-ok.db"),
            DatabaseLocation.defaultFile("Windows 10", "C:/Users/me", emptyMap()),
        )
    }
}
