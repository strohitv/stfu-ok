package ink.stroh.stfuok.adapter.legacycsharp

import ink.stroh.stfuok.core.domain.LegacyCSharpCheck
import ink.stroh.stfuok.core.port.outbound.ScriptContext
import ink.stroh.stfuok.core.port.outbound.ScriptSession

/** CS5 P7: what [FolderLegacyCSharpRuntime] needs of the host; the real one is [LegacyCSharpHost]. */
interface CSharpHost {
    /** The requirements the host checks for the old installation in [folder] (CS4 P10). */
    fun check(folder: String): LegacyCSharpCheck

    /**
     * A session with the constants and referenced assemblies of [context]; [warn] gets each assembly that did not load.
     * A start that fails throws, naming the reason.
     */
    fun start(folder: String, context: ScriptContext, warn: (String) -> Unit = {}): ScriptSession
}
