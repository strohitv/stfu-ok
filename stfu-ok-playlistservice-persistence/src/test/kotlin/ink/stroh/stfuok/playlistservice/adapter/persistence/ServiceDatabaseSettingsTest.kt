package ink.stroh.stfuok.playlistservice.adapter.persistence

import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** PS3 P5: the stfuok.playlistservice.database.* keys, read once at start. */
class ServiceDatabaseSettingsTest {

    private val folder = Path.of("/srv/playlistservice")

    private fun settings(vararg values: Pair<String, String>) =
        ServiceDatabaseSettings.from(values.toMap().mapKeys { "stfuok.playlistservice.database.${it.key}" }::get, folder)

    @Test
    fun withoutKeysItIsSqliteInTheFolderAndPostgresqlHasItsDefaults() {
        assertEquals(
            ServiceDatabaseSettings(
                ServiceDatabaseVendor.SQLITE,
                Path.of("/srv/playlistservice", "playlistservice.db"),
                ServicePostgresSettings("localhost", 5432, "stfu_ok_playlistservice", "stfu_ok_playlistservice", null),
            ),
            settings(),
        )
    }

    @Test
    fun everyKeyIsReadTheVendorInAnyCaseAndBlankValuesCountAsMissing() {
        val read = settings(
            "vendor" to "PostgreSQL",
            "postgresql.host" to " db.example.org ",
            "postgresql.port" to "6543",
            "postgresql.name" to "",
            "postgresql.user" to "service",
            "postgresql.password-file" to "/etc/playlistservice/password",
        )

        assertEquals(
            ServiceDatabaseSettings(
                ServiceDatabaseVendor.POSTGRESQL,
                Path.of("/srv/playlistservice", "playlistservice.db"),
                ServicePostgresSettings("db.example.org", 6543, "stfu_ok_playlistservice", "service", Path.of("/etc/playlistservice/password")),
            ),
            read,
        )
        assertEquals(ServiceDatabaseVendor.SQLITE, settings("vendor" to "  ").vendor)
    }

    @Test
    fun anUnknownVendorOrAnInvalidPortRefusesTheStartNamingTheValue() {
        val messages = listOf(
            { settings("vendor" to "mysql") },
            { settings("postgresql.port" to "0") },
            { settings("postgresql.port" to "65536") },
            { settings("postgresql.port" to "fivethousand") },
        ).map { assertFailsWith<ServiceDatabaseException> { it() }.message }

        assertEquals(
            listOf(
                "Unknown database 'mysql' in stfuok.playlistservice.database.vendor; use sqlite or postgresql",
                "Invalid PostgreSQL port '0' in stfuok.playlistservice.database.postgresql.port; use 1 to 65535",
                "Invalid PostgreSQL port '65536' in stfuok.playlistservice.database.postgresql.port; use 1 to 65535",
                "Invalid PostgreSQL port 'fivethousand' in stfuok.playlistservice.database.postgresql.port; use 1 to 65535",
            ),
            messages,
        )
    }

    @Test
    fun thePasswordFileIsNotShownBecauseItsNameSuggestsASecret() {
        assertEquals(
            "ServicePostgresSettings(host=localhost, port=5432, name=n, user=u)",
            ServicePostgresSettings("localhost", 5432, "n", "u", Path.of("/etc/secret")).toString(),
        )
    }
}
