package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AutoUploaderSettings
import ink.stroh.stfuok.core.port.outbound.AutoUploaderSettingsRepository

/** Starts with [settings] as if they were stored. */
class InMemoryAutoUploaderSettingsRepository(private var settings: AutoUploaderSettings = AutoUploaderSettings()) :
    AutoUploaderSettingsRepository {

    override fun load(): AutoUploaderSettings = settings

    override fun save(settings: AutoUploaderSettings) {
        this.settings = settings
    }
}
