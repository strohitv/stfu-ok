package ink.stroh.stfuok.adapter.script

import ink.stroh.stfuok.core.port.outbound.ScriptContext
import ink.stroh.stfuok.core.port.outbound.ScriptOutcome
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/** ADD 1, DEC QL2, Q39d, Q87: extra JARs that the user lists, globally or per template. */
class ExtraJarsTest {

    @TempDir
    lateinit var directory: Path

    private val port by lazy { KotlinScriptPort() }

    private fun session(vararg jars: String) = port.open(ScriptContext(mapOf("template" to "Let's Play"), jars.toList()))

    @Test
    fun aClassOfAListedJarCanBeUsed() {
        val jar = TestJars.greeting(directory, "greeting", "Hallo")

        assertEquals(ScriptOutcome.Value("Hallo"), session(jar.toString()).run("extra.Greeting.hello()"))
    }
}
