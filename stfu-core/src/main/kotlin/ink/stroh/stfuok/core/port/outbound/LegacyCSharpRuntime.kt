package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.LegacyCSharpCheck

/** Outbound port: runs C# scripts with the user's old stfu installation in [folder] (DEC X12, Q356, CS3 P2). */
interface LegacyCSharpRuntime {
    /** Checks the requirements for [folder] now (CS3 P5). */
    fun check(folder: String): LegacyCSharpCheck

    /** One session per video, as [ScriptPort.open]; only called after [check] gave [LegacyCSharpCheck.Met]. */
    fun open(folder: String, context: ScriptContext): ScriptSession
}
