package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.AutoUploaderSettingsRepository

class InMemoryAutoUploaderSettingsRepositoryTest : AutoUploaderSettingsRepositoryContract() {
    override fun createRepository(): AutoUploaderSettingsRepository = InMemoryAutoUploaderSettingsRepository()
}
