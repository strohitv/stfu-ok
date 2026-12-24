package ink.stroh.stfuok.playlistservice.testkit

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistInfo
import ink.stroh.stfuok.playlistservice.core.domain.Privacy
import ink.stroh.stfuok.playlistservice.core.domain.VideoInfo
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubePort
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Contract every [YouTubePort] implementation must fulfil (PS4 test 4, P10): FakeYouTube and the Google adapter. */
abstract class YouTubePortContract {

    protected abstract val youTube: YouTubePort

    /** A channel the port holds a sign-in for. */
    protected abstract val channel: ChannelId

    /** YouTube knows [video] under [videoId], as [channel] sees it. */
    protected abstract fun videoExists(videoId: String, video: VideoInfo)

    /** [channel] owns [playlists], in this order; each is also found by its id. */
    protected abstract fun channelHasPlaylists(playlists: List<PlaylistInfo>)

    /** YouTube does not know [videoId] (a real YouTube needs nothing for that). */
    protected open fun videoIsUnknown(videoId: String) {}

    /** YouTube does not know [playlistId]. */
    protected open fun playlistIsUnknown(playlistId: String) {}

    /** The next sign-in made in the window belongs to this channel; gives what the window sends. */
    protected abstract fun signInGives(youTubeChannelId: String, title: String): LinkRequest

    private fun <T> ok(result: YouTubeResult<T>): T = assertIs<YouTubeResult.Ok<T>>(result, "$result").value

    @Test
    fun aKnownVideoGivesTitlePrivacyAndPublishTime() {
        val publishAt = Instant.parse("2026-12-30T17:00:00Z")
        videoExists("video000001", VideoInfo("Erstes Video", Privacy.PUBLIC, null))
        videoExists("video000002", VideoInfo("Geplantes Video", Privacy.PRIVATE, publishAt))
        videoExists("video000003", VideoInfo("Nicht gelistet", Privacy.UNLISTED, null))

        assertEquals(VideoInfo("Erstes Video", Privacy.PUBLIC, null), ok(youTube.video(channel, "video000001")))
        assertEquals(VideoInfo("Geplantes Video", Privacy.PRIVATE, publishAt), ok(youTube.video(channel, "video000002")))
        assertEquals(VideoInfo("Nicht gelistet", Privacy.UNLISTED, null), ok(youTube.video(channel, "video000003")))
    }

    @Test
    fun anUnknownVideoIsNull() {
        videoExists("video000001", VideoInfo("Erstes Video", Privacy.PUBLIC, null))
        videoIsUnknown("video000009")

        assertEquals(null, ok(youTube.video(channel, "video000009")))
    }

    @Test
    fun aPlaylistOfTheChannelIsFoundByIdAndAnUnknownOneIsNull() {
        channelHasPlaylists(listOf(PlaylistInfo("PLaaaaaaaaaaaa", "Folgen"), PlaylistInfo("PLbbbbbbbbbbbb", "Shorts")))
        playlistIsUnknown("PLzzzzzzzzzzzz")

        assertEquals(PlaylistInfo("PLbbbbbbbbbbbb", "Shorts"), ok(youTube.playlist(channel, "PLbbbbbbbbbbbb")))
        assertEquals(null, ok(youTube.playlist(channel, "PLzzzzzzzzzzzz")))
    }

    @Test
    fun theChannelsPlaylistsComeInYouTubesOrder() {
        val playlists = listOf(
            PlaylistInfo("PLcccccccccccc", "Zuletzt"),
            PlaylistInfo("PLaaaaaaaaaaaa", "Folgen"),
            PlaylistInfo("PLbbbbbbbbbbbb", "Shorts"),
        )
        channelHasPlaylists(playlists)

        assertEquals(playlists, ok(youTube.playlists(channel)))
    }

    @Test
    fun aPlaylistContainsAVideoOnlyAfterItWasAdded() {
        channelHasPlaylists(listOf(PlaylistInfo("PLaaaaaaaaaaaa", "Folgen")))
        videoExists("video000001", VideoInfo("Erstes Video", Privacy.PUBLIC, null))

        assertEquals(false, ok(youTube.contains(channel, "PLaaaaaaaaaaaa", "video000001")))
        ok(youTube.add(channel, "PLaaaaaaaaaaaa", "video000001"))
        assertEquals(true, ok(youTube.contains(channel, "PLaaaaaaaaaaaa", "video000001")))
    }

    @Test
    fun aLinkGivesTheSignedInChannelWithACredential() {
        val request = signInGives("UC-linked", "Mein Kanal")

        val linked = ok(youTube.link(request))

        assertEquals("UC-linked", linked.youTubeChannelId)
        assertEquals("Mein Kanal", linked.title)
        assertTrue(linked.credential.isNotBlank())
    }
}
