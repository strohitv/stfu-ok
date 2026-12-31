package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.core.domain.TemplateSettings
import ink.stroh.stfuok.core.port.outbound.TemplateSettingsRepository

/** [TemplateSettingsRepository] on the app_setting table, keys "templates.*" (DEC Q77, P3). */
class JdbcTemplateSettingsRepository(
    database: Database,
    private val log: System.Logger = System.getLogger(JdbcTemplateSettingsRepository::class.java.name),
) : TemplateSettingsRepository {
    private val settings = AppSettings(database)

    override fun load(): TemplateSettings {
        val values = SettingValues(PREFIX, settings.read(PREFIX), log)
        return TemplateSettings(madeForKidsDefault = values.boolean("madeForKidsDefault", TemplateSettings().madeForKidsDefault))
    }

    override fun save(settings: TemplateSettings) =
        this.settings.write(PREFIX, mapOf("madeForKidsDefault" to settings.madeForKidsDefault.toString()))

    private companion object {
        const val PREFIX = "templates"
    }
}
