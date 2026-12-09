package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.PlaylistServiceSettings
import ink.stroh.stfuok.core.port.outbound.PlaylistServiceSettingsRepository

class InMemoryPlaylistServiceSettingsRepository : PlaylistServiceSettingsRepository {
    private var settings = PlaylistServiceSettings()

    override fun load(): PlaylistServiceSettings = settings

    override fun save(settings: PlaylistServiceSettings) {
        this.settings = settings
    }
}
