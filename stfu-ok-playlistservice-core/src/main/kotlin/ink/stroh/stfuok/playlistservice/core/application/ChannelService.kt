package ink.stroh.stfuok.playlistservice.core.application

import ink.stroh.stfuok.playlistservice.core.domain.Channel
import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest
import ink.stroh.stfuok.playlistservice.core.port.inbound.ChannelPort
import ink.stroh.stfuok.playlistservice.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.playlistservice.core.port.outbound.ChannelRepository
import ink.stroh.stfuok.playlistservice.core.port.outbound.TokenStore
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubePort
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult

/** The channel use cases of the playlist service. */
class ChannelService(
    private val youTube: YouTubePort,
    private val channels: ChannelRepository,
    private val tokens: TokenStore,
) : ChannelPort {

    override fun link(request: LinkRequest): UseCaseResult<Channel> {
        val linked = (youTube.link(request) as YouTubeResult.Ok).value
        val known = channels.findByYouTubeChannelId(linked.youTubeChannelId)
        val channel = if (known == null) {
            channels.add(linked.title, linked.youTubeChannelId)
        } else {
            known.copy(title = linked.title).also { channels.update(it) }
        }
        tokens.save(channel.id, linked.credential)
        return UseCaseResult.Success(channel)
    }
}
