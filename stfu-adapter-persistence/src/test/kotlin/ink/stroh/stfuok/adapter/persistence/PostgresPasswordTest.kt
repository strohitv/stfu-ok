package ink.stroh.stfuok.adapter.persistence

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** DEC Q74: the PostgreSQL password comes from STFU_DATABASE_PASSWORD or a password file, never the config file. */
class PostgresPasswordTest {

    @TempDir
    lateinit var directory: Path

    @Test
    fun theEnvironmentVariableWinsOverThePasswordFile() {
        val file = Files.writeString(directory.resolve("password"), "from-file")

        assertEquals("from-env", PostgresPassword.resolve(mapOf("STFU_DATABASE_PASSWORD" to "from-env"), file))
    }

    /** Like a Docker secret: the whole file without the line break an editor adds at the end. */
    @Test
    fun withoutTheVariableThePasswordFileIsReadWithoutItsFinalLineBreak() {
        val file = Files.writeString(directory.resolve("password"), "sec ret\r\n")

        assertEquals("sec ret", PostgresPassword.resolve(emptyMap(), file))
    }

    /** A server that trusts local connections needs none; one that does not refuses the sign-in (DEC Q76). */
    @Test
    fun withoutVariableAndFileThereIsNoPassword() {
        assertEquals(null, PostgresPassword.resolve(emptyMap(), null))
    }

    @Test
    fun aPasswordFileThatCannotBeReadStopsTheStartWithAClearProblem() {
        val missing = directory.resolve("missing")

        val failure = assertFailsWith<DatabaseStartException> { PostgresPassword.resolve(emptyMap(), missing) }

        assertEquals(DatabaseProblem.PASSWORD_FILE_UNREADABLE to listOf(missing.toString()), failure.problem to failure.arguments)
    }
}
