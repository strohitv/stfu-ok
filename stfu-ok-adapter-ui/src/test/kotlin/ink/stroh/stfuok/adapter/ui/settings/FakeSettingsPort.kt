package ink.stroh.stfuok.adapter.ui.settings

import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.EditSettings
import ink.stroh.stfuok.core.port.inbound.SettingsPort
import ink.stroh.stfuok.core.port.inbound.SettingsView
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import java.time.Duration

/** Records the calls and where they ran ([onCore] tells whether the caller is on the core executor). */
class FakeSettingsPort(private val onCore: () -> Boolean = { true }) : SettingsPort {
    var stored = SettingsView(Duration.ofSeconds(10), Duration.ofMinutes(10), Duration.ofSeconds(5), "*.part;*.tmp;*.crdownload", false)
    var readRefusal: UseCaseError? = null
    var saveRefusal: UseCaseError? = null
    val calls = mutableListOf<String>()
    val saved = mutableListOf<EditSettings>()

    override fun settings(caller: CallerContext): UseCaseResult<SettingsView> {
        calls += "settings" + if (onCore()) "" else " off core"
        return readRefusal?.let { UseCaseResult.Failure(it) } ?: UseCaseResult.Success(stored)
    }

    override fun saveSettings(caller: CallerContext, settings: EditSettings): UseCaseResult<SettingsView> {
        calls += "saveSettings" + if (onCore()) "" else " off core"
        saveRefusal?.let { return UseCaseResult.Failure(it) }
        saved += settings
        stored = SettingsView(settings.pollingInterval, settings.safetyRescanInterval, settings.stabilityPeriod, settings.ignoredFiles, settings.madeForKidsDefault)
        return UseCaseResult.Success(stored)
    }
}
