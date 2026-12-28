package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.LegacyCSharpSettings
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.LegacyCSharpSupportPort
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.LegacyCSharpSettingsRepository

/** Legacy C# Support (DEC X12): the folder of the old installation (CS3 P4). */
class LegacyCSharpSupport(
    private val settings: LegacyCSharpSettingsRepository,
) : LegacyCSharpSupportPort {
    override fun folder(caller: CallerContext): UseCaseResult<String> = UseCaseResult.Success(settings.load().folder)

    override fun saveFolder(caller: CallerContext, folder: String): UseCaseResult<String> {
        settings.save(LegacyCSharpSettings(folder))
        return folder(caller)
    }
}
