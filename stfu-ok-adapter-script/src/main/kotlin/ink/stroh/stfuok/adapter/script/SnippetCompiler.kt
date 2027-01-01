package ink.stroh.stfuok.adapter.script

import org.jetbrains.kotlin.cli.common.messages.MessageCollector
import org.jetbrains.kotlin.com.intellij.openapi.util.Disposer
import org.jetbrains.kotlin.scripting.compiler.plugin.impl.K2ReplCompiler
import org.jetbrains.kotlin.scripting.compiler.plugin.impl.ScriptDiagnosticsMessageCollector
import java.io.File
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.script.experimental.api.CompiledScript
import kotlin.script.experimental.api.ResultWithDiagnostics
import kotlin.script.experimental.api.ScriptDiagnostic
import kotlin.script.experimental.host.toScriptSource
import kotlin.script.experimental.util.LinkedSnippet

/** Compiles code into the next snippet of one REPL history: later code sees what earlier code defined. */
internal interface SnippetCompiler : AutoCloseable {
    fun compile(code: String): CompiledSnippet
}

internal sealed interface CompiledSnippet {
    /** The snippet, linked to the earlier ones of its history. */
    data class Snippet(val linked: LinkedSnippet<CompiledScript>) : CompiledSnippet

    data class Error(val reason: String) : CompiledSnippet
}

/** The K2 REPL compiler of Kotlin, public only in an experimental `impl` package (DEC Q83). */
internal class K2SnippetCompiler(classpath: List<File>) : SnippetCompiler {
    private val disposable = Disposer.newDisposable()
    private val compiler = K2ReplCompiler(
        K2ReplCompiler.createCompilationState(
            ScriptDiagnosticsMessageCollector(MessageCollector.NONE),
            disposable,
            StfuScriptDefinition.compilation(classpath),
        ),
    )
    private var snippets = 0

    override fun compile(code: String): CompiledSnippet =
        when (val result = blocking { compiler.compile(code.toScriptSource("snippet${++snippets}.kts")) }) {
            is ResultWithDiagnostics.Success -> CompiledSnippet.Snippet(result.value)
            is ResultWithDiagnostics.Failure -> CompiledSnippet.Error(reason(result.reports))
        }

    override fun close() {
        Disposer.dispose(disposable)
    }
}

/** The errors of [reports], each with its line, for the log (DEC Q39c). */
internal fun reason(reports: List<ScriptDiagnostic>): String =
    reports.filter { it.severity >= ScriptDiagnostic.Severity.ERROR }
        .joinToString("; ") { report -> report.message + (report.location?.let { " (line ${it.start.line})" } ?: "") }

/** The scripting API's suspend functions finish without suspending; this runs one on the calling thread. */
internal fun <T> blocking(block: suspend () -> T): T {
    var result: Result<T>? = null
    block.startCoroutine(Continuation(EmptyCoroutineContext) { result = it })
    return checkNotNull(result) { "the script compiler suspended" }.getOrThrow()
}
