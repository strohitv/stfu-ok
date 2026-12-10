package ink.stroh.stfuok.adapter.script

import ink.stroh.stfuok.core.port.outbound.ScriptContext
import ink.stroh.stfuok.core.port.outbound.ScriptOutcome
import kotlin.test.Test
import kotlin.test.assertEquals

/** The Kotlin script runtime (spec/04 Scripting, ADD 1, DEC Q83-Q87), with the real K2 REPL compiler. */
class KotlinScriptPortTest {

    private val port = KotlinScriptPort()

    private fun session() = port.open(ScriptContext(emptyMap(), emptyList()))

    @Test
    fun theValueOfTheLastExpressionIsTheText() {
        assertEquals(ScriptOutcome.Value("3"), session().run("1 + 2"))
    }

    /** analysis/06 1.5: "" when the result is null or the code is a statement. */
    @Test
    fun aStatementUnitOrNullGivesAnEmptyText() {
        val session = session()

        assertEquals(List(3) { ScriptOutcome.Value("") }, listOf(session.run("val a = 1"), session.run("println()"), session.run("null")))
    }
}
