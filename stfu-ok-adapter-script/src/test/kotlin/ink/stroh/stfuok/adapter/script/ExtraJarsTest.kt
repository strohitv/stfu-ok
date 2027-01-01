package ink.stroh.stfuok.adapter.script

import ink.stroh.stfuok.core.port.outbound.ScriptContext
import ink.stroh.stfuok.core.port.outbound.ScriptOutcome
import ink.stroh.stfuok.testkit.RecordingLogger
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** ADD 1, DEC QL2, Q39d, Q87: extra JARs that the user lists, globally or per template. */
class ExtraJarsTest {

    @TempDir
    lateinit var directory: Path

    private val log = RecordingLogger()

    /** Outside [directory]: on Windows the compiler keeps the copies mapped until the JVM ends, so they cannot be deleted. */
    private val copies: Path = Files.createTempDirectory("stfu-ok-test-script-jars")

    private val port by lazy { untimedPort(directory, log = log, jarCopies = copies) }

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

    /** DEC Q87: a relative path is resolved against the stfu-ok app data folder, beside stfu-ok.db. */
    @Test
    fun aRelativePathIsResolvedAgainstTheAppDataFolder() {
        TestJars.greeting(directory, "greeting", "Hallo")

        assertEquals(ScriptOutcome.Value("Hallo"), session("greeting.jar").run("extra.Greeting.hello()"))
    }

    /** DEC Q87, as the old app (analysis/06 1.6): an entry that cannot be loaded is logged and skipped, the rest runs. */
    @Test
    fun anEntryThatIsNoReadableJarIsLoggedAndSkipped() {
        TestJars.greeting(directory, "greeting", "Hallo")
        Files.writeString(directory.resolve("notes.jar"), "no jar")

        val outcome = session("missing.jar", "notes.jar", "greeting.jar").run("extra.Greeting.hello()")

        assertEquals(ScriptOutcome.Value("Hallo"), outcome)
        assertEquals(
            listOf("missing.jar", "notes.jar").map { "WARNING Extra JAR ${directory.resolve(it)} of template Let's Play skipped: no readable JAR file" },
            log.entries,
        )
    }

    /** DEC Q39d: the global list comes before the template's, so its class wins when both have one. */
    @Test
    fun theFirstListedJarWinsWhenTwoHaveTheSameClass() {
        val global = TestJars.greeting(directory, "global", "global")
        val template = TestJars.greeting(directory, "template", "template")

        assertEquals(ScriptOutcome.Value("global"), session(global.toString(), template.toString()).run("extra.Greeting.hello()"))
    }

    /** Windows cannot replace or delete a JAR that is open or mapped; scripts use a copy, so the listed JAR stays free. */
    @Test
    fun scriptsLoadTheClassesOfACopyOfTheListedJar() {
        val jar = TestJars.greeting(directory, "greeting", "Hallo")

        val outcome = session(jar.toString()).run("java.nio.file.Path.of(extra.Greeting::class.java.protectionDomain.codeSource.location.toURI()).toString()")

        val loadedFrom = Path.of(assertIs<ScriptOutcome.Value>(outcome).text)
        assertTrue(loadedFrom.startsWith(copies), "$loadedFrom")
        assertNotEquals(jar, loadedFrom)
    }

    /** The compiler keeps its classpath mapped, so it must see the copies only. */
    @Test
    fun theCompilerGetsTheCopiesOnly() {
        val jar = TestJars.greeting(directory, "greeting", "Hallo")
        val compiled = mutableListOf<File>()
        val port = KotlinScriptPort(Duration.ofSeconds(10), { jars -> compiled += jars; K2SnippetCompiler(jars) }, jarFolder = directory, jarCopies = copies, timer = TestTimer())

        val outcome = port.open(ScriptContext(mapOf("template" to "Let's Play"), listOf(jar.toString()))).run("extra.Greeting.hello()")

        assertEquals(ScriptOutcome.Value("Hallo"), outcome)
        assertEquals(1, compiled.size)
        assertTrue(compiled.single().toPath().startsWith(copies), "${compiled.single()}")
    }

    /** The copies of an earlier run are no longer used; a new run removes them, so old JAR versions do not pile up. */
    @Test
    fun theCopiesOfAnEarlierRunAreRemovedWhenThePortStarts() {
        val old = Files.createDirectories(copies.resolve("0123456789abcdef0123456789abcdef"))
        Files.writeString(old.resolve("lib.jar"), "old copy")

        KotlinScriptPort(directory, log = log, jarCopies = copies)

        assertFalse(Files.exists(old))
        assertTrue(Files.isDirectory(copies))
    }

    /** Like an unreadable entry (DEC Q87): a JAR that cannot be copied is logged and skipped, the script still runs. */
    @Test
    fun aJarThatCannotBeCopiedIsLoggedAndSkipped() {
        val jar = TestJars.greeting(directory, "greeting", "Hallo")
        val blocked = Files.writeString(directory.resolve("not-a-folder"), "")
        val port = untimedPort(directory, log = log, jarCopies = blocked)

        val outcome = port.open(ScriptContext(mapOf("template" to "Let's Play"), listOf(jar.toString()))).run("1 + 1")

        assertEquals(ScriptOutcome.Value("2"), outcome)
        assertEquals(1, log.entries.size, "${log.entries}")
        assertTrue(log.entries.single().startsWith("WARNING Extra JAR $jar of template Let's Play skipped: it cannot be copied to $blocked"), log.entries.single())
    }
}
