package ink.stroh.stfuok.playlistservice.testkit

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.port.outbound.TokenStore

/** Token store in memory. */
class InMemoryTokenStore : TokenStore {

    private val credentials = mutableMapOf<ChannelId, String>()

    override fun save(channel: ChannelId, credential: String) {
        credentials[channel] = credential
    }

    override fun load(channel: ChannelId): String? = credentials[channel]

    override fun delete(channel: ChannelId) {
        credentials.remove(channel)
    }
}
