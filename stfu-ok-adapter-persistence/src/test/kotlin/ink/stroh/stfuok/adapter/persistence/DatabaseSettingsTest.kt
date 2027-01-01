package ink.stroh.stfuok.adapter.persistence

import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** spec/11 "database selection", DEC Q75: the choice and the connection settings, read at startup. */
class DatabaseSettingsTest {

    private val defaultFile = Path.of("/data/stfu-ok/stfu.db")

    private fun settings(vararg properties: Pair<String, String>) = DatabaseSettings.from(properties.toMap()::get, defaultFile)

    @Test
    fun withoutPropertiesTheDefaultIsSqliteInTheDefaultFile() {
        assertEquals(
            DatabaseSettings(
                DatabaseVendor.SQLITE,
                defaultFile,
                PostgresSettings(host = "localhost", port = 5432, name = "stfu_ok", user = "stfu_ok", passwordFile = null),
            ),
            settings(),
        )
    }

    @Test
    fun theVendorAndThePostgresqlConnectionAreReadFromTheProperties() {
        val read = settings(
            "stfu.database.vendor" to "PostgreSQL",
            "stfu.database.file" to "/elsewhere/stfu.db",
            "stfu.database.postgresql.host" to "db.local",
            "stfu.database.postgresql.port" to "5433",
            "stfu.database.postgresql.name" to "uploads",
            "stfu.database.postgresql.user" to "marco",
            "stfu.database.postgresql.password-file" to "/run/secrets/db-password",
        )

        assertEquals(
            DatabaseSettings(
                DatabaseVendor.POSTGRESQL,
                Path.of("/elsewhere/stfu.db"),
                PostgresSettings("db.local", 5433, "uploads", "marco", Path.of("/run/secrets/db-password")),
            ),
            read,
        )
    }

    @Test
    fun anUnknownVendorStopsTheStartWithAClearProblem() {
        val failure = assertFailsWith<DatabaseStartException> { settings("stfu.database.vendor" to "mysql") }

        assertEquals(DatabaseProblem.UNKNOWN_VENDOR to listOf("mysql"), failure.problem to failure.arguments)
    }

    @Test
    fun aPortThatIsNoNumberFromOneTo65535StopsTheStartWithAClearProblem() {
        val problems = listOf("abc", "0", "65536").map { port ->
            assertFailsWith<DatabaseStartException> { settings("stfu.database.postgresql.port" to port) }
                .let { it.problem to it.arguments }
        }

        assertEquals(listOf("abc", "0", "65536").map { DatabaseProblem.INVALID_PORT to listOf(it) }, problems)
    }
}
