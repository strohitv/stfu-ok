package ink.stroh.stfuok.playlistservice.adapter.persistence

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/** PS3 P5: the PostgreSQL password from the environment variable, else the password file; no credential store. */
class ServicePostgresPasswordTest {

    @TempDir
    lateinit var folder: Path

    private val variable = "STFUOK_PLAYLISTSERVICE_DATABASE_PASSWORD"

    @Test
    fun theVariableComesFirstThenTheFileWithoutItsLineEnd() {
        val file = Files.writeString(folder.resolve("password"), "from-file\r\n")

        assertEquals("from-variable", ServicePostgresPassword.resolve(mapOf(variable to "from-variable"), file))
        assertEquals("from-file", ServicePostgresPassword.resolve(emptyMap(), file))
        assertNull(ServicePostgresPassword.resolve(emptyMap(), null))
    }

    @Test
    fun anUnreadablePasswordFileRefusesTheStartNamingTheFile() {
        val missing = folder.resolve("missing")

        val failure = assertFailsWith<ServiceDatabaseException> { ServicePostgresPassword.resolve(emptyMap(), missing) }

        assertEquals("The PostgreSQL password file $missing cannot be read", failure.message)
    }
}
