package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.LegacyCSharpCheck
import ink.stroh.stfuok.core.port.outbound.LegacyCSharpRuntime
import ink.stroh.stfuok.core.port.outbound.ScriptContext
import ink.stroh.stfuok.core.port.outbound.ScriptSession

/** A C# runtime whose check answer the test sets; its sessions are those of [scripts]. */
class FakeLegacyCSharpRuntime : LegacyCSharpRuntime {
    /** The answer of the next checks. */
    var answer: LegacyCSharpCheck = LegacyCSharpCheck.Met

    /** Thrown by the next checks when set, like a broken adapter would. */
    var throwing: RuntimeException? = null

    /** Every folder checked, in order. */
    val checked = mutableListOf<String>()

    /** Every folder a session was opened for, in order. */
    val opened = mutableListOf<String>()

    /** The sessions, with the context each one got. */
    val scripts = FakeScriptPort()

    override fun check(folder: String): LegacyCSharpCheck {
        checked += folder
        throwing?.let { throw it }
        return answer
    }

    override fun open(folder: String, context: ScriptContext): ScriptSession {
        opened += folder
        return scripts.open(context)
    }
}
