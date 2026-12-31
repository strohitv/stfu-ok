package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.TemplateSettings
import ink.stroh.stfuok.core.port.outbound.TemplateSettingsRepository

class InMemoryTemplateSettingsRepository : TemplateSettingsRepository {
    private var settings = TemplateSettings()

    override fun load(): TemplateSettings = settings

    override fun save(settings: TemplateSettings) {
        this.settings = settings
    }
}
