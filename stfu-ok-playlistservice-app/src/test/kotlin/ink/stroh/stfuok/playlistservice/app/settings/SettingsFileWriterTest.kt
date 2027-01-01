package ink.stroh.stfuok.playlistservice.app.settings

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** PS5 test 6 (P5): a setting changed while running is written into playlistservice.properties. */
class SettingsFileWriterTest {
    @TempDir
    lateinit var folder: Path

    private val file: Path get() = folder.resolve("playlistservice.properties")

    @Test
    fun `a key is changed in place, other keys and comments are kept`() {
        file.writeText("# Einstellungen\nstfuok.playlistservice.server.port=4000\nstfuok.playlistservice.log-level = info\n\n# Ende\n")

        SettingsFileWriter(folder).set("stfuok.playlistservice.log-level", "debug")

        assertEquals("# Einstellungen\nstfuok.playlistservice.server.port=4000\nstfuok.playlistservice.log-level=debug\n\n# Ende\n", file.readText())
    }

    @Test
    fun `a key that is not in the file is appended`() {
        file.writeText("stfuok.playlistservice.server.port=4000")

        SettingsFileWriter(folder).set("stfuok.playlistservice.setup-question", "never")

        assertEquals("stfuok.playlistservice.server.port=4000\nstfuok.playlistservice.setup-question=never\n", file.readText())
    }

    @Test
    fun `a missing file is created with just that key and no temporary file is left`() {
        SettingsFileWriter(folder).set("stfuok.playlistservice.log-level", "warn")

        assertEquals("stfuok.playlistservice.log-level=warn\n", file.readText())
        assertEquals(listOf("playlistservice.properties"), folder.listDirectoryEntries().map { it.name })
    }

    @Test
    fun `a value that would need escaping is refused`() {
        assertFailsWith<IllegalArgumentException> { SettingsFileWriter(folder).set("stfuok.playlistservice.log-level", "a\nb=c") }
    }

}
