package ink.stroh.stfuok.adapter.legacycsharp

import ink.stroh.stfuok.core.domain.LegacyCSharpCheck
import ink.stroh.stfuok.core.port.outbound.ScriptContext
import ink.stroh.stfuok.core.port.outbound.ScriptSession
import ink.stroh.stfuok.testkit.FakeScriptPort

/** A host whose check answer, warnings and start failure the test sets; its sessions are those of [scripts]. */
class FakeCSharpHost : CSharpHost {
    var answer: LegacyCSharpCheck = LegacyCSharpCheck.Met

    /** The assemblies the next starts report as not loaded. */
    var warnings = emptyList<String>()

    /** Thrown by the next starts when set. */
    var startFailure: RuntimeException? = null

    val checked = mutableListOf<String>()
    val started = mutableListOf<String>()
    val scripts = FakeScriptPort()

    override fun check(folder: String): LegacyCSharpCheck {
        checked += folder
        return answer
    }

    override fun start(folder: String, context: ScriptContext, warn: (String) -> Unit): ScriptSession {
        started += folder
        startFailure?.let { throw it }
        warnings.forEach(warn)
        return scripts.open(context)
    }
}
