package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.core.domain.UpdaterSettings
import ink.stroh.stfuok.core.port.outbound.UpdaterSettingsRepository

/** [UpdaterSettingsRepository] on the app_setting table, keys "updater.*" (DEC Q77). */
class JdbcUpdaterSettingsRepository(
    database: Database,
    private val log: System.Logger = System.getLogger(JdbcUpdaterSettingsRepository::class.java.name),
) : UpdaterSettingsRepository {
    private val settings = AppSettings(database)

    override fun load(): UpdaterSettings {
        val values = SettingValues(PREFIX, settings.read(PREFIX), log)
        val defaults = UpdaterSettings()
        return UpdaterSettings(
            showReleaseNotes = values.boolean("showReleaseNotes", defaults.showReleaseNotes),
            includePreReleases = values.boolean("includePreReleases", defaults.includePreReleases),
            lastStartedVersion = values.optionalText("lastStartedVersion", defaults.lastStartedVersion),
        )
    }

    override fun save(settings: UpdaterSettings) = this.settings.write(
        PREFIX,
        mapOf(
            "showReleaseNotes" to settings.showReleaseNotes.toString(),
            "includePreReleases" to settings.includePreReleases.toString(),
            "lastStartedVersion" to settings.lastStartedVersion.orEmpty(),
        ),
    )

    private companion object {
        const val PREFIX = "updater"
    }
}
