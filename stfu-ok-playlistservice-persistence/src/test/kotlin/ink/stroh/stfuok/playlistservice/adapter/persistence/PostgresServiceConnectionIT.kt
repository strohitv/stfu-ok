package ink.stroh.stfuok.playlistservice.adapter.persistence

import java.net.ServerSocket
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

/** PS3 P5, test 14: a failed connection ends the start with the kind of problem and never shows the password. */
class PostgresServiceConnectionIT {

    private val server = ServicePostgresTestDatabase.server

    private fun settings(port: Int = server.firstMappedPort, name: String = server.databaseName) = ServiceDatabaseSettings(
        ServiceDatabaseVendor.POSTGRESQL,
        Path.of("unused.db"),
        ServicePostgresSettings(server.host, port, name, server.username, null),
    )

    private fun password(value: String?) = listOfNotNull(value?.let { ServicePostgresPassword.VARIABLE to it }).toMap()

    private fun failure(settings: ServiceDatabaseSettings, password: String?) =
        assertFailsWith<ServiceDatabaseException> { ServiceDataSource.open(settings, password(password)).close() }.message.orEmpty()

    private fun expected(settings: ServiceDatabaseSettings, problem: String) = with(settings.postgres) {
        "The PostgreSQL database $name on $host:$port (user $user) cannot be opened: $problem"
    }

    @Test
    fun aWrongOrMissingPasswordIsARefusedSignInAndTheMessageNeverShowsIt() {
        val wrong = failure(settings(), "wrong-password")
        val missing = failure(settings(), null)

        assertEquals(expected(settings(), "the server refused the sign-in"), wrong.substringBefore(" (driver"))
        assertFalse("wrong-password" in wrong)
        assertEquals(expected(settings(), "the server refused the sign-in"), missing.substringBefore(" (driver"))
    }

    @Test
    fun aMissingDatabaseAndAPortWithoutServerAreNamed() {
        val missingDatabase = settings(name = "no_such_database")
        val noServer = settings(port = ServerSocket(0).use { it.localPort })

        assertEquals(expected(missingDatabase, "the database does not exist"), failure(missingDatabase, server.password).substringBefore(" (driver"))
        assertEquals(expected(noServer, "the server cannot be reached"), failure(noServer, server.password).substringBefore(" (driver"))
    }

    @Test
    fun theRightSettingsOpenThePoolWithThePasswordFromTheEnvironment() {
        ServiceDataSource.open(settings(), password(server.password)).use { pool ->
            assertEquals(1, pool.connection.use { it.createStatement().executeQuery("SELECT 1").run { next(); getInt(1) } })
        }
    }
}
