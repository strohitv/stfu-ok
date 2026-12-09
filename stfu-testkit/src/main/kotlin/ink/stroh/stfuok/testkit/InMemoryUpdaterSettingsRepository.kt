package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.UpdaterSettings
import ink.stroh.stfuok.core.port.outbound.UpdaterSettingsRepository

class InMemoryUpdaterSettingsRepository : UpdaterSettingsRepository {
    private var settings = UpdaterSettings()

    override fun load(): UpdaterSettings = settings

    override fun save(settings: UpdaterSettings) {
        this.settings = settings
    }
}
