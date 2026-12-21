package ink.stroh.stfuok.playlistservice.testkit

import ink.stroh.stfuok.playlistservice.core.domain.Channel
import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.port.outbound.ChannelRepository

/** Channel repository in memory; ids count up from 1. */
class InMemoryChannelRepository : ChannelRepository {

    private val channels = linkedMapOf<ChannelId, Channel>()
    private var nextId = 1L

    override fun add(title: String, youTubeChannelId: String): Channel {
        val channel = Channel(ChannelId(nextId++), title, youTubeChannelId)
        channels[channel.id] = channel
        return channel
    }

    override fun update(channel: Channel) {
        check(channel.id in channels) { "unknown channel ${channel.id}" }
        channels[channel.id] = channel
    }

    override fun find(id: ChannelId): Channel? = channels[id]

    override fun findByYouTubeChannelId(youTubeChannelId: String): Channel? =
        channels.values.firstOrNull { it.youTubeChannelId == youTubeChannelId }

    override fun list(): List<Channel> = channels.values.toList()

    override fun delete(id: ChannelId) {
        channels.remove(id)
    }
}
