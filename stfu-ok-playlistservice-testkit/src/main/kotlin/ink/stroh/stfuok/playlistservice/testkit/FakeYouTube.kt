package ink.stroh.stfuok.playlistservice.testkit

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistInfo
import ink.stroh.stfuok.playlistservice.core.port.outbound.LinkedChannel
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubePort
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult

/** YouTube port with answers the test sets beforehand; records what was asked. */
class FakeYouTube : YouTubePort {

    /** The answer to the next link calls. */
    var linkAnswer: YouTubeResult<LinkedChannel> = YouTubeResult.Failed(YouTubeResult.Kind.PERMANENT, "not scripted")
    val linkRequests = mutableListOf<LinkRequest>()

    override fun link(request: LinkRequest): YouTubeResult<LinkedChannel> {
        linkRequests += request
        return linkAnswer
    }

    /** The playlists per channel; a channel without an entry fails as not scripted. */
    val playlists = mutableMapOf<ChannelId, YouTubeResult<List<PlaylistInfo>>>()

    override fun playlists(channel: ChannelId): YouTubeResult<List<PlaylistInfo>> =
        playlists[channel] ?: YouTubeResult.Failed(YouTubeResult.Kind.PERMANENT, "not scripted")
}
