package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.SettingsPort
import ink.stroh.stfuok.core.port.inbound.SettingsView
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.AutoUploaderSettingsRepository
import ink.stroh.stfuok.core.port.outbound.TemplateSettingsRepository

/** Reads and saves the settings of the settings dialog (DEC Q149-Q151, P1-P2). */
class SettingsService(
    private val autoUploader: AutoUploaderSettingsRepository,
    private val templates: TemplateSettingsRepository,
) : SettingsPort {
    override fun settings(caller: CallerContext): UseCaseResult<SettingsView> {
        val stored = autoUploader.load()
        return UseCaseResult.Success(
            SettingsView(
                pollingInterval = stored.pollingInterval,
                safetyRescanInterval = stored.safetyRescanInterval,
                stabilityPeriod = stored.stabilityPeriod,
                ignoredFiles = stored.ignoredFiles,
                madeForKidsDefault = templates.load().madeForKidsDefault,
            ),
        )
    }
}
