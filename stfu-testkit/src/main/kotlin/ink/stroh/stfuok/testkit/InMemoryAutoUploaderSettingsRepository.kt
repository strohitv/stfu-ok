package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AutoUploaderSettings
import ink.stroh.stfuok.core.port.outbound.AutoUploaderSettingsRepository

class InMemoryAutoUploaderSettingsRepository : AutoUploaderSettingsRepository {
    private var settings = AutoUploaderSettings()

    override fun load(): AutoUploaderSettings = settings

    override fun save(settings: AutoUploaderSettings) {
        this.settings = settings
    }
}
