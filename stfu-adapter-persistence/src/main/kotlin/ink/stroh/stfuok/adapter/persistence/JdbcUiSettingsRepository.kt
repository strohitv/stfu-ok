package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.core.domain.UiSettings
import ink.stroh.stfuok.core.port.outbound.UiSettingsRepository

/** [UiSettingsRepository] on the app_setting table, key "ui.language" (DEC Q77, X3); blank means not chosen. */
class JdbcUiSettingsRepository(database: Database) : UiSettingsRepository {
    private val settings = AppSettings(database)

    override fun load(): UiSettings = UiSettings(settings.read(PREFIX)["language"]?.takeIf { it.isNotBlank() })

    override fun save(settings: UiSettings) = this.settings.write(PREFIX, mapOf("language" to settings.language.orEmpty()))

    private companion object {
        const val PREFIX = "ui"
    }
}
