package ink.stroh.stfuok.adapter.script

import ink.stroh.stfuok.core.port.outbound.ScriptContext
import ink.stroh.stfuok.core.port.outbound.ScriptOutcome
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** ADD 1, DEC QL2, Q39d, Q87: extra JARs that the user lists, globally or per template. */
class ExtraJarsTest {

    @TempDir
    lateinit var directory: Path

    private val port by lazy { KotlinScriptPort(directory) }

    private fun session(vararg jars: String) = port.open(ScriptContext(mapOf("template" to "Let's Play"), jars.toList()))

    @Test
    fun aClassOfAListedJarCanBeUsed() {
        val jar = TestJars.greeting(directory, "greeting", "Hallo")

        assertEquals(ScriptOutcome.Value("Hallo"), session(jar.toString()).run("extra.Greeting.hello()"))
    }

    /** DEC Q87: the JARs are part of the compile cache key, so code compiled with a JAR is not reused without it. */
    @Test
    fun codeCompiledWithAJarIsNotReusedWithoutIt() {
        val jar = TestJars.greeting(directory, "greeting", "Hallo")
        session(jar.toString()).run("extra.Greeting.hello()")

        assertIs<ScriptOutcome.CompileError>(session().run("extra.Greeting.hello()"))
    }

    /** DEC Q87: size and modification time of each JAR are part of the cache key. */
    @Test
    fun aChangedJarGivesANewCompile() {
        val jar = TestJars.withBody(directory, "lib", "public static String hello() { return \"Hallo\"; }")
        session(jar.toString()).run("extra.Greeting.hello()")
        TestJars.withBody(directory, "lib", "public static int hello() { return 42; }")

        assertEquals(ScriptOutcome.Value("42"), session(jar.toString()).run("extra.Greeting.hello()"))
    }

    /** DEC Q87: a relative path is resolved against the stfu-ok app data folder, beside stfu.db. */
    @Test
    fun aRelativePathIsResolvedAgainstTheAppDataFolder() {
        TestJars.greeting(directory, "greeting", "Hallo")

        assertEquals(ScriptOutcome.Value("Hallo"), session("greeting.jar").run("extra.Greeting.hello()"))
    }
}
