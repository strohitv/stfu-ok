package ink.stroh.stfuok.adapter.legacycsharp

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
import java.time.Duration
import kotlin.test.assertEquals

/** CS5 P5: the timeouts and the end of a host, by the Kotlin rules of DEC Q84 (Windows only). */
@EnabledOnOs(OS.WINDOWS)
@Timeout(value = 60, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class LegacyCSharpSessionIT {

    @TempDir
    lateinit var folder: Path

    @AfterEach
    fun endLeftoverHosts() = HostFixture.endLeftoverHosts()

    private val context = ScriptContext(emptyMap(), emptyList())

    /** CS5 test 5: a run over its timeout is TimedOut, its host is ended, and later runs are refused. */
    @Test
    fun aRunOverItsTimeoutEndsTheHostAndLaterRunsAreRefused() {
        val session = LegacyCSharpHost(HostFixture.hostExe, runTimeout = Duration.ofSeconds(1)).start(HostFixture.installation(folder).toString(), context)

        val timedOut = session.run("while (true) { }")
        val left = HostFixture.hostsLeft()
        val next = session.run("1 + 1")
        session.close()

        assertEquals(ScriptOutcome.TimedOut, timedOut)
        assertEquals(0, left)
        assertEquals(ScriptOutcome.RuntimeError("an earlier script of this video timed out"), next)
    }

    /** CS5 test 6, P5: a host that ends by itself gives a runtime error for that run and every later one; closed refuses. */
    @Test
    fun aHostThatEndsGivesARuntimeErrorForThisAndEveryLaterRun() {
        val session = LegacyCSharpHost(HostFixture.hostExe).start(HostFixture.installation(folder).toString(), context)

        val outcomes = listOf("System.Environment.Exit(3)", "1 + 1").map(session::run)
        session.close()
        val closed = session.run("1 + 1")

        val ended = ScriptOutcome.RuntimeError("the C# host ended")
        assertEquals(listOf(ended, ended, ScriptOutcome.RuntimeError("the script session is closed")), outcomes + closed)
    }

    /** CS5 test 7, P4: a host without READY within the start timeout is ended; its session names the timeout. */
    @Test
    fun aHostWithoutReadyWithinTheStartTimeoutIsEndedAndItsSessionNamesIt() {
        val installation = HostFixture.installation(folder)
        val functions = installation.resolve("lib").resolve("STFU.Lib.Youtube.Automation.dll")
        Files.delete(functions)
        HostFixture.compileLibrary(
            "namespace STFU.Lib.Youtube.Automation.Programming { public static class StandardFunctions { " +
                "public static string[] GlobalFunctions { get { return new[] { \"while (true) { }\" }; } } } }",
            functions,
        )
        val runtime = FolderLegacyCSharpRuntime(LegacyCSharpHost(HostFixture.hostExe, startTimeout = Duration.ofSeconds(2)))

        val outcome = runtime.open(installation.toString(), context).run("1 + 1")

        assertEquals(ScriptOutcome.RuntimeError("the C# host did not start: the C# host did not answer within 2 s"), outcome)
        assertEquals(0, HostFixture.hostsLeft())
    }
}
