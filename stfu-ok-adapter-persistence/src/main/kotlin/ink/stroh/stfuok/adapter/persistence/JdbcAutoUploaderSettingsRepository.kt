package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.core.domain.AutoUploaderSettings
import ink.stroh.stfuok.core.port.outbound.AutoUploaderSettingsRepository

/**
 * [AutoUploaderSettingsRepository] on the app_setting table, keys "autoUploader.*" (DEC Q77): durations as ISO
 * text, an empty safety rescan interval for "no safety rescan".
 */
class JdbcAutoUploaderSettingsRepository(
    database: Database,
    private val log: System.Logger = System.getLogger(JdbcAutoUploaderSettingsRepository::class.java.name),
) : AutoUploaderSettingsRepository {
    private val settings = AppSettings(database)

    override fun load(): AutoUploaderSettings {
        val values = SettingValues(PREFIX, settings.read(PREFIX), log)
        val defaults = AutoUploaderSettings()
        return AutoUploaderSettings(
            stabilityPeriod = values.duration("stabilityPeriod", defaults.stabilityPeriod) { it >= AutoUploaderSettings.MIN_STABILITY_PERIOD },
            ignoredFiles = values.text("ignoredFiles", defaults.ignoredFiles),
            pollingInterval = values.duration("pollingInterval", defaults.pollingInterval) { it >= AutoUploaderSettings.MIN_POLLING_INTERVAL },
            safetyRescanInterval = values.optionalDuration("safetyRescanInterval", defaults.safetyRescanInterval) {
                it >= AutoUploaderSettings.MIN_SAFETY_RESCAN_INTERVAL
            },
            missesForPolling = values.int("missesForPolling", defaults.missesForPolling),
            missWindow = values.duration("missWindow", defaults.missWindow),
        )
    }

    override fun save(settings: AutoUploaderSettings) = this.settings.write(
        PREFIX,
        mapOf(
            "stabilityPeriod" to settings.stabilityPeriod.toString(),
            "ignoredFiles" to settings.ignoredFiles,
            "pollingInterval" to settings.pollingInterval.toString(),
            "safetyRescanInterval" to settings.safetyRescanInterval?.toString().orEmpty(),
            "missesForPolling" to settings.missesForPolling.toString(),
            "missWindow" to settings.missWindow.toString(),
        ),
    )

    private companion object {
        const val PREFIX = "autoUploader"
    }
}
