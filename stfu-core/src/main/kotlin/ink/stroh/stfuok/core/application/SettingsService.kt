package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.AutoUploaderSettings
import ink.stroh.stfuok.core.domain.TemplateSettings
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.EditSettings
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.SettingsPort
import ink.stroh.stfuok.core.port.inbound.SettingsView
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.domain.UiSettings
import ink.stroh.stfuok.core.port.outbound.UiSettingsRepository
import ink.stroh.stfuok.core.port.outbound.EndActionSettingsRepository
import ink.stroh.stfuok.core.port.outbound.AutoUploaderSettingsRepository
import ink.stroh.stfuok.core.port.outbound.TemplateSettingsRepository

/** Reads and saves the settings of the settings dialog (DEC Q149-Q151, P1-P2). */
class SettingsService(
    private val autoUploader: AutoUploaderSettingsRepository,
    private val templates: TemplateSettingsRepository,
    private val endActions: EndActionSettingsRepository,
    private val ui: UiSettingsRepository,
) : SettingsPort {
    override fun saveSettings(caller: CallerContext, settings: EditSettings): UseCaseResult<SettingsView> {
        tooLow(settings)?.let { return it }
        autoUploader.save(
            autoUploader.load().copy(
                pollingInterval = settings.pollingInterval,
                safetyRescanInterval = settings.safetyRescanInterval,
                stabilityPeriod = settings.stabilityPeriod,
                ignoredFiles = settings.ignoredFiles,
            ),
        )
        templates.save(TemplateSettings(settings.madeForKidsDefault))
        endActions.save(settings.endActions)
        ui.save(UiSettings(settings.language, settings.noVisibleTray, settings.appearance))
        return settings(caller)
    }

    override fun settings(caller: CallerContext): UseCaseResult<SettingsView> {
        val stored = autoUploader.load()
        return UseCaseResult.Success(
            SettingsView(
                pollingInterval = stored.pollingInterval,
                safetyRescanInterval = stored.safetyRescanInterval,
                stabilityPeriod = stored.stabilityPeriod,
                ignoredFiles = stored.ignoredFiles,
                madeForKidsDefault = templates.load().madeForKidsDefault,
                endActions = endActions.load(),
                language = ui.load().language,
                noVisibleTray = ui.load().noVisibleTray,
                appearance = ui.load().appearance,
            ),
        )
    }

    /** DEC P2: INVALID_SETTING for the first value below its minimum, in the order of the dialog. */
    private fun tooLow(settings: EditSettings): UseCaseResult.Failure? = listOf(
        Triple("pollingInterval", settings.pollingInterval, AutoUploaderSettings.MIN_POLLING_INTERVAL),
        Triple("safetyRescanInterval", settings.safetyRescanInterval, AutoUploaderSettings.MIN_SAFETY_RESCAN_INTERVAL),
        Triple("stabilityPeriod", settings.stabilityPeriod, AutoUploaderSettings.MIN_STABILITY_PERIOD),
    ).firstOrNull { (_, value, minimum) -> value != null && value < minimum }
        ?.let { (field, _, minimum) -> failure(ErrorCode.INVALID_SETTING, field, minimum.seconds) }
}
