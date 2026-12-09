package ink.stroh.stfuok.adapter.persistence

import java.net.ServerSocket
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

/** spec/11 "clear error messages", DEC Q76: a failed connection ends the start with the kind of problem. */
class PostgresConnectionIT {

    private val server = PostgresTestDatabase.server

    private fun settings(port: Int = server.firstMappedPort, name: String = server.databaseName) =
        PostgresSettings(server.host, port, name, server.username, null)

    private fun failure(settings: PostgresSettings, password: String?) =
        assertFailsWith<DatabaseStartException> { PostgresDataSource.open(settings, password).close() }

    @Test
    fun aWrongPasswordIsARefusedSignInAndTheMessageNeverShowsIt() {
        val settings = settings()

        val failure = failure(settings, "wrong-password")

        assertEquals(DatabaseProblem.SIGN_IN_REFUSED, failure.problem)
        assertEquals(listOf(settings.host, settings.port.toString(), settings.name, settings.user), failure.arguments.take(4))
        assertFalse("wrong-password" in failure.message.orEmpty())
    }

    @Test
    fun aMissingPasswordIsARefusedSignIn() {
        assertEquals(DatabaseProblem.SIGN_IN_REFUSED, failure(settings(), null).problem)
    }

    @Test
    fun aDatabaseTheServerDoesNotHaveIsMissing() {
        assertEquals(DatabaseProblem.DATABASE_MISSING, failure(settings(name = "no_such_database"), server.password).problem)
    }

    @Test
    fun aPortWithoutServerIsUnreachable() {
        val freePort = ServerSocket(0).use { it.localPort }

        assertEquals(DatabaseProblem.SERVER_UNREACHABLE, failure(settings(port = freePort), server.password).problem)
    }

    @Test
    fun theRightSettingsOpenThePool() {
        PostgresDataSource.open(settings(), server.password).use { pool ->
            assertEquals(1, pool.connection.use { it.createStatement().executeQuery("SELECT 1").run { next(); getInt(1) } })
        }
    }
}
