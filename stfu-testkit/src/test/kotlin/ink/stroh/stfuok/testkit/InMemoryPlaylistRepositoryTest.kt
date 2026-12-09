package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.PlaylistRepository

class InMemoryPlaylistRepositoryTest : PlaylistRepositoryContract() {
    override fun createRepository(): PlaylistRepository = InMemoryPlaylistRepository()
}
