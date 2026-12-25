package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.jdbc.Database
import ink.stroh.stfuok.core.domain.PlaylistServiceSettings
import ink.stroh.stfuok.core.port.outbound.PlaylistServiceSettingsRepository

/** [PlaylistServiceSettingsRepository] on the app_setting table, keys "playlistService.*" (DEC Q52, Q77); no password. */
class JdbcPlaylistServiceSettingsRepository(
    database: Database,
    private val log: System.Logger = System.getLogger(JdbcPlaylistServiceSettingsRepository::class.java.name),
) : PlaylistServiceSettingsRepository {
    private val settings = AppSettings(database)

    override fun load(): PlaylistServiceSettings {
        val values = SettingValues(PREFIX, settings.read(PREFIX), log)
        val defaults = PlaylistServiceSettings()
        return PlaylistServiceSettings(
            enabled = values.boolean("enabled", defaults.enabled),
            host = values.text("host", defaults.host),
            port = values.optionalInt("port", defaults.port) { it in 1..65535 },
            user = values.text("user", defaults.user),
            address = values.text("address", defaults.address),
            trustedFingerprint = values.optionalText("trustedFingerprint", defaults.trustedFingerprint),
        )
    }

    override fun save(settings: PlaylistServiceSettings) = this.settings.write(
        PREFIX,
        mapOf(
            "enabled" to settings.enabled.toString(),
            "host" to settings.host,
            "port" to settings.port?.toString().orEmpty(),
            "user" to settings.user,
            "address" to settings.address,
            "trustedFingerprint" to settings.trustedFingerprint.orEmpty(),
        ),
    )

    private companion object {
        const val PREFIX = "playlistService"
    }
}
