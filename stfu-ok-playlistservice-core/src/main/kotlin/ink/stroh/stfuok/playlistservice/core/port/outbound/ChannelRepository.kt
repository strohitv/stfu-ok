package ink.stroh.stfuok.playlistservice.core.port.outbound

import ink.stroh.stfuok.playlistservice.core.domain.Channel
import ink.stroh.stfuok.playlistservice.core.domain.ChannelId

/** Outbound port: the linked channels. */
interface ChannelRepository {
    /** Stores a new channel and gives it an id. */
    fun add(title: String, youTubeChannelId: String): Channel
    fun update(channel: Channel)
    fun find(id: ChannelId): Channel?
    fun findByYouTubeChannelId(youTubeChannelId: String): Channel?
    fun list(): List<Channel>
    fun delete(id: ChannelId)
}
