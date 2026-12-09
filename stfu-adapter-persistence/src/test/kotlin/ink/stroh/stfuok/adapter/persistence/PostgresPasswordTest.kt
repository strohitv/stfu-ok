package ink.stroh.stfuok.adapter.persistence

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q74: the PostgreSQL password comes from STFU_DATABASE_PASSWORD or a password file, never the config file. */
class PostgresPasswordTest {

    @TempDir
    lateinit var directory: Path

    @Test
    fun theEnvironmentVariableWinsOverThePasswordFile() {
        val file = Files.writeString(directory.resolve("password"), "from-file")

        assertEquals("from-env", PostgresPassword.resolve(mapOf("STFU_DATABASE_PASSWORD" to "from-env"), file))
    }
}
