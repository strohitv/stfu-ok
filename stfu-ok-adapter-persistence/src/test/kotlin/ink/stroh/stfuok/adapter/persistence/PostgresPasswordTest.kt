package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.core.port.outbound.CredentialKey
import ink.stroh.stfuok.testkit.InMemoryCredentialStore
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * DEC Q74, Q92: the PostgreSQL password comes from STFUOK_DATABASE_PASSWORD, a password file or the credential store,
 * never the config file.
 */
class PostgresPasswordTest {

    @TempDir
    lateinit var directory: Path

    private val credentials = InMemoryCredentialStore()

    @Test
    fun theEnvironmentVariableWinsOverThePasswordFile() {
        val file = Files.writeString(directory.resolve("password"), "from-file")

        assertEquals("from-env", PostgresPassword.resolve(mapOf("STFUOK_DATABASE_PASSWORD" to "from-env"), file, credentials))
    }

    /** Like a Docker secret: the whole file without the line break an editor adds at the end. */
    @Test
    fun withoutTheVariableThePasswordFileIsReadWithoutItsFinalLineBreak() {
        val file = Files.writeString(directory.resolve("password"), "sec ret\r\n")

        assertEquals("sec ret", PostgresPassword.resolve(emptyMap(), file, credentials))
    }

    @Test
    fun withoutVariableAndFileThePasswordComesFromTheCredentialStore() {
        credentials.save(CredentialKey(null, "postgresql-password"), "from-store")
        val file = Files.writeString(directory.resolve("password"), "from-file")

        assertEquals("from-store", PostgresPassword.resolve(emptyMap(), null, credentials))
        assertEquals("from-file", PostgresPassword.resolve(emptyMap(), file, credentials))
    }

    /** A server that trusts local connections needs none; one that does not refuses the sign-in (DEC Q76). */
    @Test
    fun withoutVariableAndFileThereIsNoPassword() {
        assertEquals(null, PostgresPassword.resolve(emptyMap(), null, credentials))
    }

    @Test
    fun aPasswordFileThatCannotBeReadStopsTheStartWithAClearProblem() {
        val missing = directory.resolve("missing")

        val failure = assertFailsWith<DatabaseStartException> { PostgresPassword.resolve(emptyMap(), missing, credentials) }

        assertEquals(DatabaseProblem.PASSWORD_FILE_UNREADABLE to listOf(missing.toString()), failure.problem to failure.arguments)
    }
}
