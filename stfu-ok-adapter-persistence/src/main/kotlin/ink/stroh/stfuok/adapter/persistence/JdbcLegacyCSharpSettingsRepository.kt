package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.core.domain.LegacyCSharpSettings
import ink.stroh.stfuok.core.port.outbound.LegacyCSharpSettingsRepository
import ink.stroh.stfuok.jdbc.Database

/** [LegacyCSharpSettingsRepository] on the app_setting table, key "legacyCSharp.folder" (CS3 P4; missing means blank). */
class JdbcLegacyCSharpSettingsRepository(database: Database) : LegacyCSharpSettingsRepository {
    private val settings = AppSettings(database)

    override fun load(): LegacyCSharpSettings = LegacyCSharpSettings(settings.read(PREFIX)["folder"].orEmpty())

    override fun save(settings: LegacyCSharpSettings) = this.settings.write(PREFIX, mapOf("folder" to settings.folder))

    private companion object {
        const val PREFIX = "legacyCSharp"
    }
}
