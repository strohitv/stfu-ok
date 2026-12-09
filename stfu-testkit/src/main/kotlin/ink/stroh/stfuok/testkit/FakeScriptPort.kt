package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.ScriptContext
import ink.stroh.stfuok.core.port.outbound.ScriptOutcome
import ink.stroh.stfuok.core.port.outbound.ScriptPort
import ink.stroh.stfuok.core.port.outbound.ScriptSession

/** A script engine whose outcomes the test sets per code; any other code gives the value "<code>!". */
class FakeScriptPort : ScriptPort {

    /** The outcome for a piece of code. */
    val outcomes = mutableMapOf<String, ScriptOutcome>()

    /** Code whose run throws, like a broken adapter would. */
    val throwing = mutableMapOf<String, RuntimeException>()

    /** Runs with each piece of code, before its outcome; lets tests look at the world while a script runs. */
    var onRun: (String) -> Unit = {}

    /** Every session opened, in order. */
    val sessions = mutableListOf<Session>()

    override fun open(context: ScriptContext): ScriptSession = Session(context).also { sessions += it }

    inner class Session(val context: ScriptContext) : ScriptSession {
        /** The code run in this session, in order. */
        val ran = mutableListOf<String>()
        var closed = false
            private set

        override fun run(code: String): ScriptOutcome {
            ran += code
            onRun(code)
            throwing[code]?.let { throw it }
            return outcomes[code] ?: ScriptOutcome.Value("$code!")
        }

        override fun close() {
            closed = true
        }
    }
}
