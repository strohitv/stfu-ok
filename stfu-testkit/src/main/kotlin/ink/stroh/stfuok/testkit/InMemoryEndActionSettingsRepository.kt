package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.EndActionSettings
import ink.stroh.stfuok.core.port.outbound.EndActionSettingsRepository

class InMemoryEndActionSettingsRepository : EndActionSettingsRepository {
    private var settings = EndActionSettings()

    override fun load(): EndActionSettings = settings

    override fun save(settings: EndActionSettings) {
        this.settings = settings
    }
}
