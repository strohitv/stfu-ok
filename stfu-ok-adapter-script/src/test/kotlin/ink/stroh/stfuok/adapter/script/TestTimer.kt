package ink.stroh.stfuok.adapter.script

import ink.stroh.stfuok.core.port.outbound.ScriptOutcome
import java.nio.file.Path
import java.time.Duration
import java.util.concurrent.Future

/**
 * A [RunTimer] for tests: no time limit, so a slow compile on a busy machine cannot end a run, except where a test
 * lets the time run out. Records each timeout it is asked for.
 */
internal class TestTimer : RunTimer {
    val asked = mutableListOf<Duration>()
    private var expiry: (() -> Boolean)? = null

    /** The next run's time is up as soon as [condition] holds, unless the run finished first. */
    fun expireNextRunWhen(condition: () -> Boolean) {
        expiry = condition
    }

    override fun await(running: Future<ScriptOutcome>, timeout: Duration): ScriptOutcome? {
        asked += timeout
        val condition = expiry.also { expiry = null } ?: return running.get()
        while (!running.isDone && !condition()) Thread.onSpinWait()
        return if (running.isDone) running.get() else null
    }
}

/** The real port without a time limit, for tests that are not about the timeout. */
internal fun untimedPort(
    jarFolder: Path = Path.of("."),
    log: System.Logger = System.getLogger(KotlinScriptPort::class.java.name),
    jarCopies: Path = jarFolder.resolve("script-jars"),
) = KotlinScriptPort(Duration.ofSeconds(10), ::K2SnippetCompiler, jarFolder = jarFolder, log = log, jarCopies = jarCopies, timer = TestTimer())
