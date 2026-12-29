package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.LegacyCSharpCheck
import ink.stroh.stfuok.core.domain.LegacyCSharpSettings
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.LegacyCSharpSupportPort
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.LegacyCSharpRuntime
import ink.stroh.stfuok.core.port.outbound.LegacyCSharpSettingsRepository
import ink.stroh.stfuok.core.port.outbound.ScriptContext
import ink.stroh.stfuok.core.port.outbound.ScriptSession

/** Legacy C# Support (DEC X12): the folder of the old installation and its requirements (CS3 P4, P5). */
class LegacyCSharpSupport(
    private val settings: LegacyCSharpSettingsRepository,
    private val runtime: LegacyCSharpRuntime,
) : LegacyCSharpSupportPort {
    override fun folder(caller: CallerContext): UseCaseResult<String> = UseCaseResult.Success(settings.load().folder)

    override fun saveFolder(caller: CallerContext, folder: String): UseCaseResult<String> {
        settings.save(LegacyCSharpSettings(folder))
        return folder(caller)
    }

    override fun requirements(caller: CallerContext): UseCaseResult<LegacyCSharpCheck> = UseCaseResult.Success(check())

    override fun check(caller: CallerContext, folder: String): UseCaseResult<LegacyCSharpCheck> =
        UseCaseResult.Success(runtime.check(folder))

    /** CS3 P8: the requirements of the saved folder, checked now. */
    fun check(): LegacyCSharpCheck = runtime.check(settings.load().folder)

    /** CS3 P8: a C# session for the saved folder; P4: [context] carries the template's referenced assemblies only. */
    fun open(context: ScriptContext): ScriptSession = runtime.open(settings.load().folder, context)
}
