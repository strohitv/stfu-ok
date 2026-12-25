package ink.stroh.stfuok.playlistservice.control

import org.junit.jupiter.api.io.TempDir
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
}
