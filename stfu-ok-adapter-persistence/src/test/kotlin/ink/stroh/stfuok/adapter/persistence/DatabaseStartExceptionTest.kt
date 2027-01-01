package ink.stroh.stfuok.adapter.persistence

import java.util.Locale
import java.util.ResourceBundle
import kotlin.test.Test
import kotlin.test.assertEquals

/** spec/11 "clear error messages", DEC Q76: one German text per problem, from the resource bundle. */
class DatabaseStartExceptionTest {

    @Test
    fun everyProblemHasAGermanText() {
        val bundle = ResourceBundle.getBundle(PersistenceMessages.BUNDLE, Locale.GERMAN)

        assertEquals(emptyList(), DatabaseProblem.entries.filter { !bundle.containsKey(it.key) || bundle.getString(it.key).isBlank() })
    }

    @Test
    fun theMessageNamesServerDatabaseAndUserWithThePortAsWritten() {
        val failure = DatabaseStartException(
            DatabaseProblem.CONNECTION_FAILED,
            listOf("db.local", "5432", "stfu_ok", "marco", "too many connections"),
        )

        assertEquals(
            "Die Verbindung zur Datenbank „stfu_ok“ auf dem PostgreSQL-Server db.local:5432 (Benutzer „marco“) ist fehlgeschlagen: too many connections",
            failure.message,
        )
    }
}
