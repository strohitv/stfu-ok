package ink.stroh.stfuok.playlistservice.control

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q314 (c): the service on this computer, read from its instance folder. */
class LocalServiceTest {
    @TempDir
    lateinit var folder: Path

    @Test
    fun theServicesDefaultFolderIsUsedUnlessTheSettingsNameAnother() {
        val default = LocalService.folder(null, "Linux", "/home/u", mapOf("XDG_DATA_HOME" to "/data"))
        val chosen = LocalService.folder(folder, "Linux", "/home/u", mapOf("XDG_DATA_HOME" to "/data"))

        assertEquals(Path.of("/data", "stfu-ok-playlistservice"), default)
        assertEquals(folder, chosen)
    }

    @Test
    fun thePortComesFromTheServicesSettingsFileElseItsDefault() {
        val withoutFile = LocalService.port(folder)
        Files.writeString(folder.resolve("playlistservice.properties"), "stfu.playlistservice.server.port=8443\nstfu.playlistservice.log-level=debug\n")

        assertEquals(45892 to 8443, withoutFile to LocalService.port(folder))
    }
}
