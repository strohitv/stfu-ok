package ink.stroh.stfuok.playlistservice.testkit

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistInfo
import ink.stroh.stfuok.playlistservice.core.domain.VideoInfo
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

    /** Videos by id; null means YouTube does not know the video. Unscripted videos fail. */
    val videos = mutableMapOf<String, YouTubeResult<VideoInfo?>>()

    /** Playlists by id, as [videos]. */
    val playlistsById = mutableMapOf<String, YouTubeResult<PlaylistInfo?>>()

    /** What each playlist holds (playlist id to video ids); [add] appends. */
    val contents = mutableMapOf<String, MutableList<String>>()

    /** The answer of the next adds; null adds the video to [contents]. */
    var addFailure: YouTubeResult.Failed? = null

    /** Every add call: (playlist id, video id). */
    val adds = mutableListOf<Pair<String, String>>()

    /** While set, every video, playlist, contains and add call fails with it (an outage, a revoked sign-in). */
    var outage: YouTubeResult.Failed? = null

    /** How many video, playlist, contains and add calls were made. */
    var calls = 0
        private set

    override fun video(channel: ChannelId, videoId: String): YouTubeResult<VideoInfo?> {
        calls++
        return outage ?: videos[videoId] ?: YouTubeResult.Failed(YouTubeResult.Kind.PERMANENT, "not scripted")
    }

    override fun playlist(channel: ChannelId, playlistId: String): YouTubeResult<PlaylistInfo?> {
        calls++
        return outage ?: playlistsById[playlistId] ?: YouTubeResult.Failed(YouTubeResult.Kind.PERMANENT, "not scripted")
    }

    override fun contains(channel: ChannelId, playlistId: String, videoId: String): YouTubeResult<Boolean> {
        calls++
        return outage ?: YouTubeResult.Ok(contents[playlistId].orEmpty().contains(videoId))
    }

    override fun add(channel: ChannelId, playlistId: String, videoId: String): YouTubeResult<Unit> {
        calls++
        outage?.let { return it }
        adds += playlistId to videoId
        addFailure?.let { return it }
        contents.getOrPut(playlistId) { mutableListOf() } += videoId
        return YouTubeResult.Ok(Unit)
    }
}
