package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.core.domain.AutoUploaderSettings
import ink.stroh.stfuok.core.port.outbound.AutoUploaderSettingsRepository
import java.time.Duration

/**
 * [AutoUploaderSettingsRepository] on the app_setting table, keys "autoUploader.*" (DEC Q77): durations as ISO
 * text, an empty safety rescan interval for "no safety rescan".
 */
class JdbcAutoUploaderSettingsRepository(database: Database) : AutoUploaderSettingsRepository {
    private val settings = AppSettings(database)

    override fun load(): AutoUploaderSettings {
        val values = settings.read(PREFIX)
        val defaults = AutoUploaderSettings()
        return AutoUploaderSettings(
            stabilityPeriod = values["stabilityPeriod"]?.let(Duration::parse) ?: defaults.stabilityPeriod,
            ignoredFiles = values["ignoredFiles"] ?: defaults.ignoredFiles,
            pollingInterval = values["pollingInterval"]?.let(Duration::parse) ?: defaults.pollingInterval,
            safetyRescanInterval = when (val stored = values["safetyRescanInterval"]) {
                null -> defaults.safetyRescanInterval
                "" -> null
                else -> Duration.parse(stored)
            },
            missesForPolling = values["missesForPolling"]?.toInt() ?: defaults.missesForPolling,
            missWindow = values["missWindow"]?.let(Duration::parse) ?: defaults.missWindow,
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
