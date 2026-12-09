package ink.stroh.stfuok.adapter.persistence

import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
