package ink.stroh.stfuok.adapter.script

import ink.stroh.stfuok.core.port.outbound.ScriptContext
import ink.stroh.stfuok.core.port.outbound.ScriptOutcome
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals

/** spec/04 "Cache compiled scripts": compiled code is reused for the same chain of code (DEC Q83, Q87). */
class ScriptCompileCacheTest {

    private var compilations = 0

    private val port = KotlinScriptPort(Duration.ofSeconds(30)) { Counting(K2SnippetCompiler()) }

    private inner class Counting(private val compiler: SnippetCompiler) : SnippetCompiler by compiler {
        override fun compile(code: String): CompiledSnippet = compiler.compile(code).also { compilations++ }
    }

    private fun session(filename: String) = port.open(ScriptContext(mapOf("filename" to filename), emptyList()))

    @Test
    fun theSameCodeInANewSessionIsNotCompiledAgainAndUsesItsConstants() {
        session("a").run("filename.uppercase()")
        val before = compilations

        val outcome = session("b").run("filename.uppercase()")

        assertEquals(before to ScriptOutcome.Value("B"), compilations to outcome)
    }
}
