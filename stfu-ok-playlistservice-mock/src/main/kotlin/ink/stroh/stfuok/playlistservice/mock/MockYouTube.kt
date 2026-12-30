package ink.stroh.stfuok.playlistservice.mock

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistInfo
import ink.stroh.stfuok.playlistservice.core.domain.Privacy
import ink.stroh.stfuok.playlistservice.core.domain.VideoInfo
import ink.stroh.stfuok.playlistservice.core.port.outbound.LinkedChannel
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubePort
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import java.util.concurrent.ConcurrentHashMap

/**
 * CS7a3 P2 (DEC Q392 a): the mock service's YouTube; nothing leaves the computer. Every sign-in gives the test channel
 * (the same as stfu-ok's mock), which has three playlists; every video id is a known video; adding a video to a
 * playlist succeeds at once and is remembered while the mock runs.
 */
class MockYouTube : YouTubePort {
    private val added = ConcurrentHashMap.newKeySet<Pair<String, String>>()

    override fun link(request: LinkRequest): YouTubeResult<LinkedChannel> =
        YouTubeResult.Ok(LinkedChannel(CHANNEL_ID, CHANNEL_TITLE, "stfu-ok-mock-credential"))

    override fun playlists(channel: ChannelId): YouTubeResult<List<PlaylistInfo>> = YouTubeResult.Ok(PLAYLISTS)

    override fun video(channel: ChannelId, videoId: String): YouTubeResult<VideoInfo?> =
        YouTubeResult.Ok(VideoInfo("Mock-Video $videoId", Privacy.PUBLIC, null))

    override fun playlist(channel: ChannelId, playlistId: String): YouTubeResult<PlaylistInfo?> =
        YouTubeResult.Ok(PLAYLISTS.firstOrNull { it.id == playlistId })

    override fun contains(channel: ChannelId, playlistId: String, videoId: String): YouTubeResult<Boolean> =
        YouTubeResult.Ok(playlistId to videoId in added)

    override fun add(channel: ChannelId, playlistId: String, videoId: String): YouTubeResult<Unit> {
        added += playlistId to videoId
        return YouTubeResult.Ok(Unit)
    }

    companion object {
        const val CHANNEL_ID = "UC-stfu-ok-mock"
        const val CHANNEL_TITLE = "stfu-ok Testkanal (Mock)"
        val PLAYLISTS = (1..3).map { PlaylistInfo("PL-stfu-ok-mock-$it", "Testplaylist $it") }
    }
}
