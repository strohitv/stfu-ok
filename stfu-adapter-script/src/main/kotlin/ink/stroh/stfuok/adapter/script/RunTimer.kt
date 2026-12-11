package ink.stroh.stfuok.adapter.script

import ink.stroh.stfuok.core.port.outbound.ScriptOutcome
import java.time.Duration
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/** Waits for a running script, compiling included, at most its timeout (DEC Q84). */
internal fun interface RunTimer {
    /** The outcome of [running], or null when [timeout] is up first. */
    fun await(running: Future<ScriptOutcome>, timeout: Duration): ScriptOutcome?

    companion object {
        /** The clock of the machine. */
        val REAL = RunTimer { running, timeout ->
            try {
                running.get(timeout.toMillis(), TimeUnit.MILLISECONDS)
            } catch (_: TimeoutException) {
                null
            }
        }
    }
}
