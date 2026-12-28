package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.LegacyCSharpSettingsRepository

class InMemoryLegacyCSharpSettingsRepositoryTest : LegacyCSharpSettingsRepositoryContract() {
    override fun createRepository(): LegacyCSharpSettingsRepository = InMemoryLegacyCSharpSettingsRepository()
}
