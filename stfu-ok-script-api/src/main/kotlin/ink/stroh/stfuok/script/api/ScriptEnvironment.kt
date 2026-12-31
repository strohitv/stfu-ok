package ink.stroh.stfuok.script.api

/**
 * Hands the constants of a video (analysis/06 1.3) to its script session. The script adapter defines each constant as
 * a value read from here, so compiled code does not depend on the values and can be cached (DEC Q83).
 */
object ScriptEnvironment {
    private val constants = ThreadLocal<Map<String, String>>()

    /** The value of the constant [name] while the script adapter runs code; "" otherwise. */
    fun constant(name: String): String = constants.get()?.get(name) ?: ""

    /** Runs [block] with [values] as the constants of the current thread. */
    fun <T> withConstants(values: Map<String, String>, block: () -> T): T {
        val previous = constants.get()
        constants.set(values)
        try {
            return block()
        } finally {
            constants.set(previous)
        }
    }
}
