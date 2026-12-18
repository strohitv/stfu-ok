package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.UiSettings
import ink.stroh.stfuok.core.port.outbound.UiSettingsRepository

class InMemoryUiSettingsRepository : UiSettingsRepository {
    private var settings = UiSettings()

    override fun load(): UiSettings = settings

    override fun save(settings: UiSettings) {
        this.settings = settings
    }
}
