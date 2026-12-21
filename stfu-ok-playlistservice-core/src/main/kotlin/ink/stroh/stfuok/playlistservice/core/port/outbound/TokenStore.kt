package ink.stroh.stfuok.playlistservice.core.port.outbound

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId

/**
 * Outbound port: the YouTube credential of each channel, opaque to the core (DEC Q291). The credential store
 * where the running account can reach it, else an owner-only file (PS3).
 */
interface TokenStore {
    fun save(channel: ChannelId, credential: String)
    fun load(channel: ChannelId): String?
    fun delete(channel: ChannelId)
}
