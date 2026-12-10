package ink.stroh.stfuok.adapter.script

import ink.stroh.stfuok.core.port.outbound.ScriptContext
import ink.stroh.stfuok.core.port.outbound.ScriptOutcome
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * spec/04 "Mark clearly where sandboxing is needed", DEC Q7: scripts are trusted code in the app's process, but they
 * see only the JDK, the Kotlin standard library, the script API and their extra JARs, never the app's own classes
 * (and so none of its credential handling, spec/06 rule 10).
 */
class ScriptIsolationTest {

    private val session = KotlinScriptPort(Path.of(".")).open(ScriptContext(emptyMap(), emptyList()))

    private fun load(className: String) = session.run("Class.forName(\"$className\").simpleName")

    @Test
    fun theAppsClassesCannotBeLoadedAtRunTime() {
        val outcomes = listOf("ink.stroh.stfuok.core.port.outbound.ScriptPort", "org.jetbrains.kotlin.scripting.compiler.plugin.impl.K2ReplCompiler")
            .map { (load(it) as? ScriptOutcome.RuntimeError)?.reason?.substringBefore(":") }

        assertEquals(List(2) { "java.lang.ClassNotFoundException" }, outcomes)
    }

    @Test
    fun theAppsClassesAreUnknownToTheCompiler() {
        assertIs<ScriptOutcome.CompileError>(session.run("ink.stroh.stfuok.core.port.outbound.ScriptContext(emptyMap(), emptyList())"))
    }

    @Test
    fun theJdkTheStandardLibraryAndTheScriptApiStayVisible() {
        assertEquals(
            listOf("UUID", "Regex", "ScriptEnvironment").map { ScriptOutcome.Value(it) },
            listOf(load("java.util.UUID"), load("kotlin.text.Regex"), load("ink.stroh.stfuok.script.api.ScriptEnvironment")),
        )
    }
}
