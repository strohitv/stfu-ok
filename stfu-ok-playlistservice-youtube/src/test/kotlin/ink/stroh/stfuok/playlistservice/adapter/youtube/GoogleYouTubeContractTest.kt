package ink.stroh.stfuok.playlistservice.adapter.youtube

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistInfo
import ink.stroh.stfuok.playlistservice.core.domain.VideoInfo
import ink.stroh.stfuok.playlistservice.testkit.InMemoryTokenStore
import ink.stroh.stfuok.playlistservice.testkit.MutableClock
import ink.stroh.stfuok.playlistservice.testkit.YouTubePortContract

/** PS4 test 4: the Google adapter on the fake Google transport fulfils the port contract. */
class GoogleYouTubeContractTest : YouTubePortContract() {
    private val google = FakeServiceGoogle()
    override val channel = ChannelId(1)
    private val tokens = InMemoryTokenStore().also { it.save(channel, "1//refresh-contract") }
    override val youTube = GoogleYouTube(ServiceGoogleClient("id-1", "secret-1"), tokens, google, MutableClock())

    override fun videoExists(videoId: String, video: VideoInfo) {
        val schedule = video.publishAt?.let { ""","publishAt":"$it"""" }.orEmpty()
        val privacy = video.privacy.name.lowercase()
        google.videos[videoId] = """{"id":"$videoId","snippet":{"title":"${video.title}"},"status":{"privacyStatus":"$privacy"$schedule}}"""
    }

    override fun channelHasPlaylists(playlists: List<PlaylistInfo>) {
        google.playlists += playlists.map { it.id to it.title }
    }

    override fun signInGives(youTubeChannelId: String, title: String): LinkRequest {
        google.channel = youTubeChannelId to title
        return LinkRequest("code-contract", "verifier-contract", "http://127.0.0.1:50123/")
    }
}
