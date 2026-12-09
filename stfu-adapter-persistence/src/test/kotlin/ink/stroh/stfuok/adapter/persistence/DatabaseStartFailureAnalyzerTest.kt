package ink.stroh.stfuok.adapter.persistence

import org.springframework.beans.factory.BeanCreationException
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q76: a database that cannot be used ends the start with its German message instead of a stack trace. */
class DatabaseStartFailureAnalyzerTest {

    @Test
    fun theReportIsTheGermanMessageAndWhereToFixTheSettings() {
        val problem = DatabaseStartException(DatabaseProblem.UNKNOWN_VENDOR, listOf("mysql"))

        val analysis = DatabaseStartFailureAnalyzer().analyze(BeanCreationException("dataSource", "failed", problem))

        assertEquals(
            problem.message to PersistenceMessages.format(DatabaseStartFailureAnalyzer.ACTION_KEY, emptyList()),
            analysis?.description to analysis?.action,
        )
    }
}
