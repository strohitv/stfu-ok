package ink.stroh.stfuok.playlistservice.testkit

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistInfo
import ink.stroh.stfuok.playlistservice.core.domain.VideoInfo
import ink.stroh.stfuok.playlistservice.core.port.outbound.LinkedChannel
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult

class FakeYouTubeContractTest : YouTubePortContract() {
    private val fake = FakeYouTube()
    override val youTube = fake
    override val channel = ChannelId(1)

    override fun videoExists(videoId: String, video: VideoInfo) {
        fake.videos[videoId] = YouTubeResult.Ok(video)
    }

    override fun channelHasPlaylists(playlists: List<PlaylistInfo>) {
        fake.playlists[channel] = YouTubeResult.Ok(playlists)
        playlists.forEach { fake.playlistsById[it.id] = YouTubeResult.Ok(it) }
    }

    override fun videoIsUnknown(videoId: String) {
        fake.videos[videoId] = YouTubeResult.Ok(null)
    }

    override fun playlistIsUnknown(playlistId: String) {
        fake.playlistsById[playlistId] = YouTubeResult.Ok(null)
    }

    override fun signInGives(youTubeChannelId: String, title: String): LinkRequest {
        fake.linkAnswer = YouTubeResult.Ok(LinkedChannel(youTubeChannelId, title, "credential"))
        return LinkRequest("code", "verifier", "http://127.0.0.1:1/")
    }
}
