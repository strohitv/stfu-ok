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
}
