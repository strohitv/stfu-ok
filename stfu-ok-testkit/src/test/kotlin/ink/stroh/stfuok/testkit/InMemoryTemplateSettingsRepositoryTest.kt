package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.TemplateSettingsRepository

class InMemoryTemplateSettingsRepositoryTest : TemplateSettingsRepositoryContract() {
    override fun createRepository(): TemplateSettingsRepository = InMemoryTemplateSettingsRepository()
}
