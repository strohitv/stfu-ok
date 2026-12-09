package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.UpdaterSettingsRepository

class InMemoryUpdaterSettingsRepositoryTest : UpdaterSettingsRepositoryContract() {
    override fun createRepository(): UpdaterSettingsRepository = InMemoryUpdaterSettingsRepository()
}
