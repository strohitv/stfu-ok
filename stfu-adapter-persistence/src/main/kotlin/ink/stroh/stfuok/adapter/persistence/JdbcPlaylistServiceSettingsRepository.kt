package ink.stroh.stfuok.adapter.persistence

import ink.stroh.stfuok.core.domain.PlaylistServiceSettings
import ink.stroh.stfuok.core.port.outbound.PlaylistServiceSettingsRepository

/** [PlaylistServiceSettingsRepository] on the app_setting table, keys "playlistService.*" (DEC Q52, Q77); no password. */
class JdbcPlaylistServiceSettingsRepository(database: Database) : PlaylistServiceSettingsRepository {
    private val settings = AppSettings(database)

    override fun load(): PlaylistServiceSettings {
        val values = settings.read(PREFIX)
        val defaults = PlaylistServiceSettings()
        return PlaylistServiceSettings(
            enabled = values["enabled"]?.toBooleanStrict() ?: defaults.enabled,
            host = values["host"] ?: defaults.host,
            port = values["port"]?.let { it.ifEmpty { null }?.toInt() } ?: defaults.port,
            user = values["user"] ?: defaults.user,
        )
    }

    override fun save(settings: PlaylistServiceSettings) = this.settings.write(
        PREFIX,
        mapOf(
            "enabled" to settings.enabled.toString(),
            "host" to settings.host,
            "port" to settings.port?.toString().orEmpty(),
            "user" to settings.user,
        ),
    )

    private companion object {
        const val PREFIX = "playlistService"
    }
}
