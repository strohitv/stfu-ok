package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.EndActionSettingsRepository

class InMemoryEndActionSettingsRepositoryTest : EndActionSettingsRepositoryContract() {
    override fun createRepository(): EndActionSettingsRepository = InMemoryEndActionSettingsRepository()
}
