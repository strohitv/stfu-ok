package ink.stroh.stfuok.playlistservice.control

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** DEC Q317: the program keeps its data in its own folder "stfu-ok-playlistservice-control". */
class ControlFolderTest {
    @TempDir
    lateinit var temp: Path

    @Test
    fun theFolderLiesInTheApplicationDataOrWhereTheArgumentSaysAndIsCreated() {
        val linux = ControlFolder.of(emptyArray(), "Linux", "/home/u", mapOf("XDG_DATA_HOME" to "/data"))
        val windows = ControlFolder.of(emptyArray(), "Windows 11", "C:\\Users\\u", mapOf("APPDATA" to "C:\\AppData"))
        val given = temp.resolve("nested/control")

        val chosen = ControlFolder.of(arrayOf("--stfuok.control.folder=$given"), "Linux", "/home/u", emptyMap())
        ControlFolder.ensure(chosen)

        assertEquals(Path.of("/data", "stfu-ok-playlistservice-control"), linux)
        assertEquals(Path.of("C:\\AppData", "stfu-ok-playlistservice-control"), windows)
        assertEquals(given, chosen)
        assertTrue(Files.isDirectory(given))
    }
}
