package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.PlaylistServiceSettingsRepository

class InMemoryPlaylistServiceSettingsRepositoryTest : PlaylistServiceSettingsRepositoryContract() {
    override fun createRepository(): PlaylistServiceSettingsRepository = InMemoryPlaylistServiceSettingsRepository()
}
