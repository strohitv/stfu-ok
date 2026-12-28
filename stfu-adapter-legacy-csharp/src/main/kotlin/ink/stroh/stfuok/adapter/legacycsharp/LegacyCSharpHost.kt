package ink.stroh.stfuok.adapter.legacycsharp

import ink.stroh.stfuok.core.domain.LegacyCSharpCheck
import ink.stroh.stfuok.core.domain.LegacyCSharpRequirement
import ink.stroh.stfuok.core.port.outbound.ScriptContext
import ink.stroh.stfuok.core.port.outbound.ScriptOutcome
import ink.stroh.stfuok.core.port.outbound.ScriptSession
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.IOException
import java.nio.file.Path
import java.time.Duration
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/** CS4 P11: starts the host at [hostExe] for the old installation in a folder and talks to it over its standard streams. */
class LegacyCSharpHost(
    private val hostExe: () -> Path,
    runTimeout: Duration = Duration.ofSeconds(10),
    /** CS5 P3, P4: how long the start and the check may take; the cold start of Roslyn, not a user script. */
    private val startTimeout: Duration = Duration.ofSeconds(30),
) : CSharpHost {
    /** DEC Q84: each run waits at most the script timeout, at least 1 s, as for Kotlin. */
    private val runTimeout = maxOf(runTimeout, Duration.ofSeconds(1))

    constructor(hostExe: Path, runTimeout: Duration = Duration.ofSeconds(10), startTimeout: Duration = Duration.ofSeconds(30)) :
        this({ hostExe }, runTimeout, startTimeout)


    /** CS4 P10: the requirements the host checks for the old installation in [folder]; a host that cannot start is DOTNET. */
    override fun check(folder: String): LegacyCSharpCheck {
        val exe = try {
            builtHost()
        } catch (e: IllegalStateException) {
            return LegacyCSharpCheck.Missing(LegacyCSharpRequirement.DOTNET, e.message.orEmpty())
        }
        val process = try {
            ProcessBuilder(exe.toString(), "check", folder).redirectError(ProcessBuilder.Redirect.DISCARD).start()
        } catch (e: IOException) {
            return LegacyCSharpCheck.Missing(LegacyCSharpRequirement.DOTNET, e.message ?: "the host does not start")
        }
        process.outputStream.close()
        val pending = CompletableFuture.supplyAsync { process.inputStream.bufferedReader(Charsets.UTF_8).use { it.readLine() } }
        val line = try {
            pending.get(startTimeout.toMillis(), TimeUnit.MILLISECONDS)
        } catch (_: TimeoutException) {
            process.destroyForcibly().waitFor()
            return LegacyCSharpCheck.Missing(LegacyCSharpRequirement.DOTNET, noAnswer())
        }
        if (!process.waitFor(EXIT_WAIT_SECONDS, TimeUnit.SECONDS)) process.destroyForcibly().waitFor()
        val answer = runCatching { line?.let(HostLines::answer) }
        return when (val decoded = answer.getOrNull()) {
            HostAnswer.Met -> LegacyCSharpCheck.Met
            is HostAnswer.Missing -> LegacyCSharpCheck.Missing(decoded.requirement, decoded.text)
            else -> LegacyCSharpCheck.Missing(
                LegacyCSharpRequirement.DOTNET,
                answer.exceptionOrNull()?.message ?: if (decoded == null) "the host ended without an answer" else "unexpected host answer $decoded",
            )
        }
    }

    private fun noAnswer() = "the C# host did not answer within ${startTimeout.toSeconds()} s"

    /** The host, built first when needed (DEC Q372 a); a failed build names its reason. */
    private fun builtHost(): Path = try {
        hostExe()
    } catch (e: RuntimeException) {
        throw IllegalStateException("the C# host could not be built: ${e.message}", e)
    }

    /** A session with the constants and referenced assemblies of [context]; a host that fails is ended and named. */
    override fun start(folder: String, context: ScriptContext, warn: (String) -> Unit): HostSession {
        val process = ProcessBuilder(builtHost().toString(), "session", folder).redirectError(ProcessBuilder.Redirect.DISCARD).start()
        val session = HostSession(process, runTimeout)
        context.constants.forEach { (name, value) -> session.send(HostLines.command("CONSTANT", name, value)) }
        context.extraJars.forEach { session.send(HostLines.command("ASSEMBLY", it)) }
        session.send(HostLines.command("START"))
        while (true) {
            val line = try {
                session.lineWithin(startTimeout)
            } catch (e: RuntimeException) {
                session.close()
                throw e
            } ?: run {
                session.close()
                throw IllegalStateException(noAnswer())
            }
            when (val answer = HostLines.answer(line)) {
                HostAnswer.Ready -> return session
                is HostAnswer.Warning -> {
                    session.warnings += answer.text
                    warn(answer.text)
                }
                is HostAnswer.Failed -> session.close().also { throw IllegalStateException(answer.text) }
                else -> session.close().also { throw IllegalStateException("unexpected host answer $answer") }
            }
        }
    }

    /** The host ended before it answered. */
    internal class HostEnded : IllegalStateException("the host ended without an answer")

    private companion object {
        const val EXIT_WAIT_SECONDS = 5L
        val HOST_ENDED = ScriptOutcome.RuntimeError("the C# host ended")
    }
}

/** One host process (CS4 P7): its warnings from the start, then the runs, until [close]. */
class HostSession internal constructor(private val process: Process, private val runTimeout: Duration) : ScriptSession {
    private val input: BufferedWriter = process.outputStream.bufferedWriter(Charsets.UTF_8)
    private val output: BufferedReader = process.inputStream.bufferedReader(Charsets.UTF_8)

    /** Reads the host's answers, so that a run can wait at most its timeout. */
    private val reader = Executors.newSingleThreadExecutor { task -> Thread(task, "legacy-csharp-host").apply { isDaemon = true } }
    private var timedOut = false
    private var ended = false
    private var closed = false

    /** The referenced assemblies that could not be loaded (CS4 P8). */
    val warnings = mutableListOf<String>()

    internal fun send(line: String) {
        input.write(line)
        input.write("\n")
        input.flush()
    }

    /** The next line, or null when [timeout] is up first; then the host is ended (CS5 P5). */
    internal fun lineWithin(timeout: Duration): String? {
        val pending = reader.submit<String?> { output.readLine() }
        return try {
            pending.get(timeout.toMillis(), TimeUnit.MILLISECONDS) ?: throw HostEnded()
        } catch (_: TimeoutException) {
            process.destroyForcibly().waitFor()
            null
        }
    }

    /** Runs [code] on the session's state (CS4 P9); a run over its timeout ends the host and spoils the session (Q84). */
    override fun run(code: String): ScriptOutcome {
        if (closed) return ScriptOutcome.RuntimeError("the script session is closed")
        if (timedOut) return ScriptOutcome.RuntimeError("an earlier script of this video timed out")
        if (ended) return HOST_ENDED
        val line = try {
            send(HostLines.command("RUN", code))
            lineWithin(runTimeout) ?: return ScriptOutcome.TimedOut.also { timedOut = true }
        } catch (_: IOException) {
            null
        } catch (_: ExecutionException) {
            null
        } catch (_: HostEnded) {
            null
        } ?: return HOST_ENDED.also { ended = true }
        return when (val answer = HostLines.answer(line)) {
            is HostAnswer.Value -> ScriptOutcome.Value(answer.text)
            is HostAnswer.CompileError -> ScriptOutcome.CompileError(answer.text)
            is HostAnswer.RuntimeError -> ScriptOutcome.RuntimeError(answer.text)
            else -> throw IllegalStateException("unexpected host answer $answer")
        }
    }

    /** Ends the standard input, so the host ends; a host that does not end soon is stopped. Twice does nothing. */
    override fun close() {
        if (closed) return
        closed = true
        runCatching { input.close() }
        if (!process.waitFor(EXIT_WAIT_SECONDS, TimeUnit.SECONDS)) process.destroyForcibly().waitFor()
        reader.shutdownNow()
    }

    /** The host ended before it answered. */
    internal class HostEnded : IllegalStateException("the host ended without an answer")

    private companion object {
        const val EXIT_WAIT_SECONDS = 5L
        val HOST_ENDED = ScriptOutcome.RuntimeError("the C# host ended")
    }
}
