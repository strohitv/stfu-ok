package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.LegacyCSharpSettings
import ink.stroh.stfuok.core.port.outbound.LegacyCSharpSettingsRepository

class InMemoryLegacyCSharpSettingsRepository : LegacyCSharpSettingsRepository {
    private var settings = LegacyCSharpSettings()

    override fun load(): LegacyCSharpSettings = settings

    override fun save(settings: LegacyCSharpSettings) {
        this.settings = settings
    }
}
