package ink.stroh.stfuok.adapter.persistence

import org.springframework.boot.diagnostics.AbstractFailureAnalyzer
import org.springframework.boot.diagnostics.FailureAnalysis

/** DEC Q76: Spring Boot reports a [DatabaseStartException] as its German message and a German hint, no stack trace. */
class DatabaseStartFailureAnalyzer : AbstractFailureAnalyzer<DatabaseStartException>() {
    override fun analyze(rootFailure: Throwable, cause: DatabaseStartException): FailureAnalysis =
        FailureAnalysis(cause.message, PersistenceMessages.format(ACTION_KEY, emptyList()), cause)

    companion object {
        const val ACTION_KEY = "database.startFailed.action"
    }
}
