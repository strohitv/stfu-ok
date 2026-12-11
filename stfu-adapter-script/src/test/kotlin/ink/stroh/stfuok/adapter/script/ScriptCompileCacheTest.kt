package ink.stroh.stfuok.adapter.script

import ink.stroh.stfuok.core.port.outbound.ScriptContext
import ink.stroh.stfuok.core.port.outbound.ScriptOutcome
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** spec/04 "Cache compiled scripts": compiled code is reused for the same chain of code (DEC Q83, Q87). */
class ScriptCompileCacheTest {

    private var compilations = 0

    private val port = KotlinScriptPort(Duration.ofSeconds(30), newCompiler = { Counting(K2SnippetCompiler(it)) }, timer = TestTimer())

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

    /** The session's own compiler first catches up with the cached code, so the new code sees its values. */
    @Test
    fun aSessionThatLeavesACachedChainCompilesOnlyTheNewCodeAndKeepsItsState() {
        session("a").run("var n = filename.length")
        val other = session("abc")
        other.run("var n = filename.length")
        val before = compilations

        val outcome = other.run("n * 10")

        assertEquals(ScriptOutcome.Value("30"), outcome)
        assertEquals(3, compilations - before, "the constants and the first code to catch up, then the new code")
    }

    @Test
    fun theSameCodeAfterDifferentEarlierCodeIsCompiledForItsOwnChain() {
        val first = session("a")
        first.run("val x = 1")
        first.run("x + 1")
        val second = session("a")
        second.run("val y = 1")

        assertIs<ScriptOutcome.CompileError>(second.run("x + 1"))
    }

    /** Test list (proposal accepted): in memory only, at most a fixed number of chains, the least recently used first out. */
    @Test
    fun theCacheDropsTheLeastRecentlyUsedChainBeyondItsLimit() {
        val small = KotlinScriptPort(Duration.ofSeconds(30), { Counting(K2SnippetCompiler(it)) }, cacheLimit = 2, timer = TestTimer())
        fun run(code: String) = small.open(ScriptContext(emptyMap(), emptyList())).run(code)
        run("1")
        run("2")
        val before = compilations

        run("1")

        assertEquals(2, compilations - before, "the constants to catch up, then the dropped code")
    }
}
