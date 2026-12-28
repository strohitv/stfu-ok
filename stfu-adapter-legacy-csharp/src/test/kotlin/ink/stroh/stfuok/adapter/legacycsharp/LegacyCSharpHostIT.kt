package ink.stroh.stfuok.adapter.legacycsharp

import ink.stroh.stfuok.core.domain.LegacyCSharpCheck
import ink.stroh.stfuok.core.domain.LegacyCSharpRequirement
import ink.stroh.stfuok.core.port.outbound.ScriptContext
import ink.stroh.stfuok.core.port.outbound.ScriptOutcome
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.condition.EnabledOnOs
import org.junit.jupiter.api.condition.OS
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** CS4: the real host, built with the .NET Framework's csc.exe, on a test installation with Roslyn 1.3.2 (Windows only). */
@EnabledOnOs(OS.WINDOWS)
@Timeout(value = 60, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class LegacyCSharpHostIT {

    @TempDir
    lateinit var folder: Path

    private val host = LegacyCSharpHost(HostFixture.hostExe)
    private val context = ScriptContext(emptyMap(), emptyList())

    /** The host processes of this test still running. */
    private fun hosts() = ProcessHandle.current().children().filter { it.info().command().orElse("").endsWith(HostFixture.HOST_NAME) }

    private fun hostsLeft() = hosts().count()

    /** A host that hangs blocks the test's read, which a timeout cannot interrupt; ending it ends the read. */
    @AfterEach
    fun endLeftoverHosts() = hosts().forEach { it.destroyForcibly() }

    /** CS4 test 2. */
    @Test
    fun aSessionOnTheTestInstallationIsReady() {
        val session = host.start(HostFixture.installation(folder).toString(), context)

        assertEquals(emptyList(), session.warnings)
        session.close()
    }

    /** CS4 test 2: without lib the host names the missing DLL and ends. */
    @Test
    fun withoutRoslynTheHostFailsNamingTheDllAndEnds() {
        Files.createFile(folder.resolve("STFU.AutoUploader.exe"))

        val error = runCatching { host.start(folder.toString(), context) }.exceptionOrNull()

        assertTrue("Microsoft.CodeAnalysis.CSharp.Scripting.dll" in error?.message.orEmpty(), "${error?.message}")
        assertEquals(0, hostsLeft())
    }

    /** A session on the test installation, closed after [use]. */
    private fun <T> session(context: ScriptContext = this.context, use: (HostSession) -> T): T {
        val session = host.start(HostFixture.installation(folder).toString(), context)
        try {
            return use(session)
        } finally {
            session.close()
        }
    }

    /** CS4 test 3, P9: the value's ToString(); "" for a statement or null. */
    @Test
    fun aRunGivesTheValueAsTextAndAStatementOrNullGivesNothing() {
        val outcomes = session { session -> listOf("1 + 1", "var x = 5;", "(object) null").map(session::run) }

        assertEquals(listOf(ScriptOutcome.Value("2"), ScriptOutcome.Value(""), ScriptOutcome.Value("")), outcomes)
    }

    /** CS4 test 4, analysis/17 section 6: one state per session; later runs see earlier variables and functions. */
    @Test
    fun laterRunsSeeTheVariablesAndFunctionsOfEarlierRuns() {
        val outcomes = session { session ->
            listOf("var episode = 12;", "string Title(int n) { return \"Folge \" + n; }", "Title(episode)", "episode + 1").map(session::run)
        }

        assertEquals(listOf("", "", "Folge 12", "13").map { ScriptOutcome.Value(it) }, outcomes)
    }

    /** CS4 test 5, P9, DEC Q364 (a): errors are told apart and named; the state before them still works. */
    @Test
    fun errorsAreNamedAndTheStateBeforeThemStays() {
        val outcomes = session { session ->
            listOf("var episode = 12;", "undefinedName", "int.Parse(\"zwölf\")", "episode").map(session::run)
        }

        val compile = outcomes[1] as ScriptOutcome.CompileError
        val runtime = outcomes[2] as ScriptOutcome.RuntimeError
        assertTrue("CS0103" in compile.reason && "undefinedName" in compile.reason, compile.reason)
        assertTrue("FormatException" in runtime.reason, runtime.reason)
        assertEquals(ScriptOutcome.Value("12"), outcomes[3])
    }

    /** CS4 test 6, P8: the constants reach the script unchanged, also a quote, a line break and umlauts. */
    @Test
    fun theConstantsReachTheScriptUnchanged() {
        val constants = mapOf("template" to "Let's Play \"Zelda\"", "folder" to "C:\\Videos\\Größe\r\nzwei", "fileext" to ".mp4")

        val outcomes = session(ScriptContext(constants, emptyList())) { session -> listOf("template", "folder", "fileext").map(session::run) }

        assertEquals(constants.values.map { ScriptOutcome.Value(it) }, outcomes)
    }

    /** CS4 test 7, P8, DEC Q357: the parts of GlobalFunctions of the installation's DLL run first. */
    @Test
    fun theStandardFunctionsOfTheInstallationRunFirst() {
        val outcome = session { session -> session.run("Twice(\"ab\")") }

        assertEquals(ScriptOutcome.Value("abab"), outcome)
    }

    /** CS4 test 8, P8: a path, a full name and a GAC name are referenced; a wrong entry gives one warning, the session goes on. */
    @Test
    fun referencedAssembliesLoadAndAWrongOneGivesAWarning() {
        val numerics = Path.of(System.getenv("WINDIR"), "Microsoft.NET", "Framework64", "v4.0.30319", "System.Numerics.dll").toString()
        val xml = "System.Xml, Version=4.0.0.0, Culture=neutral, PublicKeyToken=b77a5c561934e089"
        val context = ScriptContext(emptyMap(), listOf(numerics, xml, "System.Web", "Nicht.Da.dll"))

        val (warnings, outcomes) = session(context) { session ->
            session.warnings.toList() to listOf(
                "System.Numerics.BigInteger.Parse(\"12345678901234567890\").ToString()",
                "new System.Xml.XmlDocument().GetType().Name",
                "System.Web.HttpUtility.HtmlEncode(\"<b>\")",
            ).map(session::run)
        }

        assertEquals(listOf("Nicht.Da.dll"), warnings)
        assertEquals(listOf("12345678901234567890", "XmlDocument", "&lt;b&gt;").map { ScriptOutcome.Value(it) }, outcomes)
    }

    /** CS4 test 9, P9: a script's console output goes to standard error and cannot break the protocol. */
    @Test
    fun aScriptsConsoleOutputDoesNotReachTheProtocol() {
        val outcome = session { session -> session.run("System.Console.WriteLine(\"x\");\n5") }

        assertEquals(ScriptOutcome.Value("5"), outcome)
    }

    /** CS4 test 10: the end of the standard input ends the host by itself; closing a session ends its host. */
    @Test
    fun theEndOfTheStandardInputEndsTheHost() {
        val installation = HostFixture.installation(folder).toString()
        val raw = ProcessBuilder(HostFixture.hostExe.toString(), "session", installation).redirectError(ProcessBuilder.Redirect.DISCARD).start()
        raw.outputStream.write("START\n".toByteArray())
        raw.outputStream.flush()
        val ready = raw.inputStream.bufferedReader().readLine()
        raw.outputStream.close()
        val ended = raw.waitFor(20, java.util.concurrent.TimeUnit.SECONDS)
        val session = host.start(installation, context)
        session.close()

        assertEquals(listOf("READY", "true", "0"), listOf(ready, "$ended", "${raw.exitValue()}"))
        assertEquals(0, hostsLeft())
    }

    /** CS4 test 11, P10: the check mode gives MET, or the first requirement that is not met. */
    @Test
    fun theCheckGivesMetOrTheFirstMissingRequirement() {
        fun installation(name: String) = HostFixture.installation(Files.createDirectory(folder.resolve(name)))
        val complete = installation("complete")
        val oldRoslyn = installation("old-roslyn").also { root ->
            val dll = root.resolve("lib").resolve("Microsoft.CodeAnalysis.dll")
            Files.delete(dll)
            HostFixture.compileLibrary("[assembly: System.Reflection.AssemblyVersion(\"1.0.0.0\")] public class Old { }", dll)
        }
        val noFunctions = installation("no-functions").also { root ->
            val dll = root.resolve("lib").resolve("STFU.Lib.Youtube.Automation.dll")
            Files.delete(dll)
            HostFixture.compileLibrary("namespace STFU.Lib.Youtube.Automation.Programming { public static class StandardFunctions { } }", dll)
        }

        val checks = listOf(complete, oldRoslyn, noFunctions).map { host.check(it.toString()) }
        val noHost = LegacyCSharpHost(folder.resolve("missing.exe")).check(complete.toString())

        assertEquals(LegacyCSharpCheck.Met, checks[0])
        assertEquals(
            listOf(LegacyCSharpRequirement.ROSLYN, LegacyCSharpRequirement.STANDARD_FUNCTIONS, LegacyCSharpRequirement.DOTNET),
            listOf(checks[1], checks[2], noHost).map { (it as LegacyCSharpCheck.Missing).requirement },
        )
        assertTrue("Microsoft.CodeAnalysis.dll" in (checks[1] as LegacyCSharpCheck.Missing).detail, "${checks[1]}")
    }
}
