package ink.stroh.stfuok.playlistservice.testkit

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.port.outbound.TaskRepository

class InMemoryTaskRepositoryTest : TaskRepositoryContract() {
    private val channels = InMemoryChannelRepository()

    override fun createRepository(): TaskRepository = InMemoryTaskRepository()

    override fun createChannel(youTubeChannelId: String): ChannelId = channels.add("Channel", youTubeChannelId).id
}
