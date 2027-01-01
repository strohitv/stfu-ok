package ink.stroh.stfuok.core.port.outbound

/** Runs template scripts and code blocks (ADD 1, DEC QL1); the Kotlin runtime is an adapter (E1). */
interface ScriptPort {
    /** One session per video: the preparation script, the fields and the cleanup share its variables (SC13). */
    fun open(context: ScriptContext): ScriptSession
}

/**
 * Everything a script receives, and nothing more (spec/06 rule 10, DEC Q7): the constants of the file and the
 * template (analysis/06 1.3) and the extra JARs to load (DEC QL2, Q39d). Never an account or a credential.
 */
data class ScriptContext(val constants: Map<String, String>, val extraJars: List<String>)

interface ScriptSession {
    /** Runs [code] on the session's state; the adapter enforces the timeout (DEC Q39g). */
    fun run(code: String): ScriptOutcome

    fun close()
}

sealed interface ScriptOutcome {
    /** The value of the last expression as text; "" for a statement or null. */
    data class Value(val text: String) : ScriptOutcome

    data class CompileError(val reason: String) : ScriptOutcome

    data class RuntimeError(val reason: String) : ScriptOutcome

    data object TimedOut : ScriptOutcome
}
