package ink.stroh.stfuok.adapter.script

import ink.stroh.stfuok.core.port.outbound.ScriptContext
import ink.stroh.stfuok.core.port.outbound.ScriptOutcome
import ink.stroh.stfuok.testkit.RecordingLogger
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The Kotlin script runtime (spec/04 Scripting, ADD 1, DEC Q83-Q87), with the real K2 REPL compiler. */
class KotlinScriptPortTest {

    private val port = KotlinScriptPort(Path.of("."))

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

    /** analysis/06 1.3. Deliberate difference: the old app put the values into code, so a '"' in a template name broke it. */
    @Test
    fun theConstantsAreValuesOfTheScript() {
        val constants = mapOf(
            "file" to "/videos/Folge 1.mp4", "filename" to "Folge 1", "fileext" to ".mp4", "filenameext" to "Folge 1.mp4",
            "folder" to "/videos", "foldername" to "videos", "template" to "Let's \"Play\" \${'$'}{x}",
        )

        val text = port.open(ScriptContext(constants, emptyList()))
            .run("listOf(file, filename, fileext, filenameext, folder, foldername, template).joinToString(\"|\")")

        assertEquals(ScriptOutcome.Value(constants.values.joinToString("|")), text)
    }

    /** SC13, analysis/06 1.1: the preparation script, the fields and the cleanup script share one state. */
    @Test
    fun valuesFunctionsAndVariablesCarryOverToLaterCode() {
        val session = session()
        session.run("val season = 2\nfun episode(n: Int) = \"S${'$'}season E${'$'}n\"\nvar count = 0")

        val outcomes = listOf(session.run("count += 5"), session.run("episode(count)"))

        assertEquals(listOf(ScriptOutcome.Value(""), ScriptOutcome.Value("S2 E5")), outcomes)
    }

    /** ADD 1, DEC QL14: the reason names the compiler's message and line; later code still sees the earlier state. */
    @Test
    fun aCompileErrorNamesItsReasonAndTheSessionGoesOn() {
        val session = session()
        session.run("val kept = 7")

        val error = session.run("val x = 1\nunknownName")

        assertEquals(
            listOf(ScriptOutcome.CompileError("Unresolved reference 'unknownName'. (line 2)"), ScriptOutcome.Value("7")),
            listOf(error, session.run("kept")),
        )
    }

    @Test
    fun eachVideoHasItsOwnSession() {
        session().run("val mine = 1")

        assertIs<ScriptOutcome.CompileError>(session().run("mine"))
    }

    /** ADD 1, DEC QL14 (the old app let it escape, analysis/06 3.2). */
    @Test
    fun aRuntimeErrorNamesTheExceptionAndTheSessionGoesOn() {
        val session = session()
        session.run("val kept = 7")

        val error = session.run("check(kept < 0) { \"too big\" }")

        assertEquals(
            listOf(ScriptOutcome.RuntimeError("java.lang.IllegalStateException: too big"), ScriptOutcome.Value("7")),
            listOf(error, session.run("kept")),
        )
    }

    @Test
    fun aResultThatCannotBecomeTextIsARuntimeError() {
        val outcome = session().run("object : Any() { override fun toString(): String = throw UnsupportedOperationException(\"no text\") }")

        assertEquals(ScriptOutcome.RuntimeError("java.lang.UnsupportedOperationException: no text"), outcome)
    }

    /** ADD 1, DEC Q85: the built-in functions in both spellings, java.io and java.nio.file without imports. */
    @Test
    fun theBuiltInFunctionsAndTheFileClassesNeedNoImport() {
        val outcome = session().run(
            "listOf(FindNumber(\"Folge 12\"), findNumber(\"a 1 b 2\", 2), RemoveLeadingZeros(\"007\"), removeLeadingZeros(\"08\"), " +
                "ReadFile(\"/fehlt\"), readFile(\"/fehlt\"), File(\"a.txt\").name, Files.exists(Path.of(\"/fehlt\"))).joinToString(\"|\")",
        )

        assertEquals(ScriptOutcome.Value("12|2|7|8|||a.txt|false"), outcome)
    }

    /** DEC Q84: the timeout counts compiling and running; the session is warmed up so only the loop can hit it. */
    @Test
    @Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    fun codeThatRunsTooLongTimesOut() {
        val session = KotlinScriptPort(Path.of("."), timeout = SHORT_TIMEOUT).open(ScriptContext(emptyMap(), emptyList()))
        session.run("val warm = 1")

        assertEquals(ScriptOutcome.TimedOut, session.run("while (true) {}"))
    }

    /** DEC Q84: a runaway script may still change the session's variables, so the session is not used again. */
    @Test
    @Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    fun afterATimeoutTheSessionRunsNothingMore() {
        val session = KotlinScriptPort(Path.of("."), timeout = SHORT_TIMEOUT).open(ScriptContext(emptyMap(), emptyList()))
        session.run("val warm = 1")
        session.run("while (true) {}")

        assertEquals(ScriptOutcome.RuntimeError("an earlier script of this video timed out"), session.run("warm"))
    }

    /** DEC Q84: the thread of a timed-out script is interrupted, so a waiting script ends and cleans up. */
    @Test
    @Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    fun aWaitingScriptIsInterruptedAtItsTimeout(@TempDir directory: Path) {
        val marker = directory.resolve("interrupted")
        val session = KotlinScriptPort(Path.of("."), timeout = SHORT_TIMEOUT).open(ScriptContext(emptyMap(), emptyList()))
        session.run("val warm = 1")

        session.run("try { Thread.sleep(60_000) } finally { Files.writeString(Path.of(\"${marker.toString().replace("\\", "/")}\"), \"x\") }")

        val deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos()
        while (!Files.exists(marker) && System.nanoTime() < deadline) Thread.onSpinWait()
        assertTrue(Files.exists(marker))
    }

    @Test
    fun aClosedSessionRunsNothingAndClosesQuietlyAgain() {
        val session = session()
        session.run("val a = 1")
        session.close()
        session.close()

        assertEquals(ScriptOutcome.RuntimeError("the script session is closed"), session.run("a"))
    }

    /** DEC Q84 "at least 1 s", like Q41: a lower value is replaced by the minimum and logged. */
    @Test
    @Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    fun aTimeoutBelowOneSecondIsRaisedToOneSecond() {
        session().run("val warm = 1")
        val log = RecordingLogger()
        val session = KotlinScriptPort(Path.of("."), timeout = Duration.ofMillis(10), log = log).open(ScriptContext(emptyMap(), emptyList()))

        val outcome = session.run("Thread.sleep(300); 1")

        assertEquals(ScriptOutcome.Value("1"), outcome)
        assertEquals(listOf("WARNING Script timeout PT0.01S is below the minimum PT1S; using PT1S"), log.entries)
    }

    private companion object {
        val SHORT_TIMEOUT: Duration = Duration.ofSeconds(2)
    }
}
