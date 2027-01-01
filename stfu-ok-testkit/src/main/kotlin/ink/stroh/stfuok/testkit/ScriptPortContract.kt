package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.ScriptContext
import ink.stroh.stfuok.core.port.outbound.ScriptOutcome
import ink.stroh.stfuok.core.port.outbound.ScriptPort
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** What every ScriptPort does (ADD 1, DEC QL14): each implementation names code for each outcome. */
abstract class ScriptPortContract {
    protected abstract val port: ScriptPort

    /** Code whose value is the text "42". */
    protected abstract val answerCode: String
    protected abstract val compileErrorCode: String
    protected abstract val runtimeErrorCode: String

    private fun session() = port.open(ScriptContext(mapOf("template" to "Vertrag"), emptyList()))

    @Test
    fun codeGivesItsValueAsText() {
        assertEquals(ScriptOutcome.Value("42"), session().run(answerCode))
    }

    @Test
    fun aCompileErrorIsReportedNotThrown() {
        assertIs<ScriptOutcome.CompileError>(session().run(compileErrorCode))
    }

    @Test
    fun aRuntimeErrorIsReportedNotThrown() {
        assertIs<ScriptOutcome.RuntimeError>(session().run(runtimeErrorCode))
    }

    @Test
    fun aSessionGoesOnAfterErrors() {
        val session = session()
        session.run(compileErrorCode)
        session.run(runtimeErrorCode)

        assertEquals(ScriptOutcome.Value("42"), session.run(answerCode))
    }

    @Test
    fun closingASessionTwiceIsHarmless() {
        val session = session()
        session.run(answerCode)

        session.close()
        session.close()
    }
}
