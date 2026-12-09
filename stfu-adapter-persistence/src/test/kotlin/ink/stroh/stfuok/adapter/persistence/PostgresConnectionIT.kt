package ink.stroh.stfuok.adapter.persistence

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
}
