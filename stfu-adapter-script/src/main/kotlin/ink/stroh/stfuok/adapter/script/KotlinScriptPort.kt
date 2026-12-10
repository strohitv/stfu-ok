package ink.stroh.stfuok.adapter.script

import ink.stroh.stfuok.core.port.outbound.ScriptContext
import ink.stroh.stfuok.core.port.outbound.ScriptOutcome
import ink.stroh.stfuok.core.port.outbound.ScriptPort
import ink.stroh.stfuok.core.port.outbound.ScriptSession
import ink.stroh.stfuok.script.api.ScriptEnvironment
import org.jetbrains.kotlin.cli.common.messages.MessageCollector
import org.jetbrains.kotlin.com.intellij.openapi.util.Disposer
import org.jetbrains.kotlin.scripting.compiler.plugin.impl.K2ReplCompiler
import org.jetbrains.kotlin.scripting.compiler.plugin.impl.ScriptDiagnosticsMessageCollector
import java.time.Duration
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.script.experimental.api.ResultValue
import kotlin.script.experimental.api.ResultWithDiagnostics
import kotlin.script.experimental.api.ScriptDiagnostic
import kotlin.script.experimental.api.ScriptEvaluationConfiguration
import kotlin.script.experimental.host.toScriptSource
import kotlin.script.experimental.jvm.K2ReplEvaluator

/** Runs template scripts with the Kotlin K2 REPL compiler, one REPL session per video (DEC Q83, SC13). */
class KotlinScriptPort(private val timeout: Duration = Duration.ofSeconds(10)) : ScriptPort {
    override fun open(context: ScriptContext): ScriptSession = Session(context, timeout)

    private class Session(private val context: ScriptContext, private val timeout: Duration) : ScriptSession {
        /** One daemon thread per session; a script that ignores interruption cannot keep the app from ending (Q84). */
        private val worker = Executors.newSingleThreadExecutor { task -> Thread(task, "script-session").apply { isDaemon = true } }
        private val disposable = Disposer.newDisposable()
        private val compiler = K2ReplCompiler(
            K2ReplCompiler.createCompilationState(
                ScriptDiagnosticsMessageCollector(MessageCollector.NONE),
                disposable,
                StfuScriptDefinition.compilation,
            ),
        )
        private val evaluator = K2ReplEvaluator()
        private var snippets = 0
        private var constantsDefined = false

        private var timedOut = false
        private var closed = false

        override fun run(code: String): ScriptOutcome {
            if (closed) return ScriptOutcome.RuntimeError("the script session is closed")
            if (timedOut) return ScriptOutcome.RuntimeError("an earlier script of this video timed out")
            val running = worker.submit<ScriptOutcome> {
                if (!constantsDefined) {
                    constantsDefined = true
                    evaluate(StfuScriptDefinition.constantDefinitions(context.constants.keys))
                }
                evaluate(code)
            }
            return try {
                running.get(timeout.toMillis(), TimeUnit.MILLISECONDS)
            } catch (_: TimeoutException) {
                running.cancel(true)
                timedOut = true
                ScriptOutcome.TimedOut
            }
        }

        private fun evaluate(code: String): ScriptOutcome = ScriptEnvironment.withConstants(context.constants) {
            val compiled = when (val result = blocking { compiler.compile(code.toScriptSource("snippet${++snippets}.kts")) }) {
                is ResultWithDiagnostics.Success -> result.value
                is ResultWithDiagnostics.Failure -> return@withConstants ScriptOutcome.CompileError(reason(result.reports))
            }
            val evaluated = when (val result = blocking { evaluator.eval(compiled, ScriptEvaluationConfiguration()) }) {
                is ResultWithDiagnostics.Success -> result.value
                is ResultWithDiagnostics.Failure -> return@withConstants ScriptOutcome.RuntimeError(reason(result.reports))
            }
            when (val result = evaluated.get().result) {
                is ResultValue.Error -> ScriptOutcome.RuntimeError(result.error.toString())
                is ResultValue.Value -> runCatching { ScriptOutcome.Value(result.value?.toString() ?: "") }
                    .getOrElse { ScriptOutcome.RuntimeError(it.toString()) }
                else -> ScriptOutcome.Value("")
            }
        }

        override fun close() {
            if (closed) return
            closed = true
            worker.shutdownNow()
            Disposer.dispose(disposable)
        }
    }
}

/** The compiler's errors, each with its line, for the log (DEC Q39c). */
private fun reason(reports: List<ScriptDiagnostic>): String =
    reports.filter { it.severity >= ScriptDiagnostic.Severity.ERROR }
        .joinToString("; ") { report -> report.message + (report.location?.let { " (line ${it.start.line})" } ?: "") }

/** The compiler's suspend functions finish without suspending; this runs one on the calling thread. */
private fun <T> blocking(block: suspend () -> T): T {
    var result: Result<T>? = null
    block.startCoroutine(Continuation(EmptyCoroutineContext) { result = it })
    return checkNotNull(result) { "the script compiler suspended" }.getOrThrow()
}
