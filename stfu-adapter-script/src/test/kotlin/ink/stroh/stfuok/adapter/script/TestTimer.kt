package ink.stroh.stfuok.adapter.script

import ink.stroh.stfuok.core.port.outbound.ScriptOutcome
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

