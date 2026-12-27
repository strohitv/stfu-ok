package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.core.domain.Appearance
import ink.stroh.stfuok.core.domain.UiSettings
import ink.stroh.stfuok.core.port.outbound.UiSettingsRepository

/** [UiSettingsRepository] on the app_setting table, keys "ui.language" (DEC Q77, X3; blank means not chosen), "ui.noVisibleTray" (KB4)
 * and "ui.appearance" (AC4b; missing or unknown means "Wie das System"). */
class JdbcUiSettingsRepository(database: Database) : UiSettingsRepository {
    private val settings = AppSettings(database)

    override fun load(): UiSettings = settings.read(PREFIX).let { stored ->
        UiSettings(
            stored["language"]?.takeIf { it.isNotBlank() },
            noVisibleTray = stored["noVisibleTray"] == "true",
            appearance = Appearance.entries.firstOrNull { it.name == stored["appearance"] } ?: Appearance.SYSTEM,
        )
    }

    override fun save(settings: UiSettings) =
        this.settings.write(PREFIX, mapOf(
            "language" to settings.language.orEmpty(), "noVisibleTray" to settings.noVisibleTray.toString(), "appearance" to settings.appearance.name,
        ))

    private companion object {
        const val PREFIX = "ui"
    }
}
