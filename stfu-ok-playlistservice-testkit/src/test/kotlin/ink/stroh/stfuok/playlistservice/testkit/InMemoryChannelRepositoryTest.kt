package ink.stroh.stfuok.playlistservice.testkit

import ink.stroh.stfuok.playlistservice.core.port.outbound.ChannelRepository

class InMemoryChannelRepositoryTest : ChannelRepositoryContract() {
    override fun createRepository(): ChannelRepository = InMemoryChannelRepository()
}
