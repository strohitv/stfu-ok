package ink.stroh.stfuok.playlistservice.adapter.persistence

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/** PS3 P5, like DEC Q75: playlistservice.properties in the instance folder; command line and environment win over it. */
class ServicePropertiesFileTest {

    @TempDir
    lateinit var folder: Path

    private val vendor = "stfuok.playlistservice.database.vendor"
    private val host = "stfuok.playlistservice.database.postgresql.host"

    @Test
    fun theFileGivesTheValuesThatTheConfigurationDoesNotGive() {
        Files.writeString(folder.resolve("playlistservice.properties"), "$vendor=postgresql\n$host=db.example.org\n")
        val configuration = mapOf(host to "localhost")

        val lookup = ServicePropertiesFile.lookup(configuration::get, folder)

        assertEquals(listOf("postgresql", "localhost", null), listOf(lookup(vendor), lookup(host), lookup("stfuok.playlistservice.database.postgresql.user")))
    }

    @Test
    fun withoutTheFileOnlyTheConfigurationCounts() {
        val lookup = ServicePropertiesFile.lookup(mapOf(vendor to "sqlite")::get, folder.resolve("not-created-yet"))

        assertEquals(listOf("sqlite", null), listOf(lookup(vendor), lookup(host)))
    }
}
