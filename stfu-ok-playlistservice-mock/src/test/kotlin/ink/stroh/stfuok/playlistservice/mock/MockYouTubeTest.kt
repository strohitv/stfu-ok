package ink.stroh.stfuok.playlistservice.mock

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistInfo
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** CS7a3 test 1 (P2): the mock's YouTube; nothing leaves the computer. */
class MockYouTubeTest {
    private val youTube = MockYouTube()
    private val channel = ChannelId(1)

    @Test
    fun aLinkGivesTheTestChannel() {
        val linked = assertIs<YouTubeResult.Ok<*>>(youTube.link(LinkRequest("any code", "verifier", "http://127.0.0.1:1/")))
        val value = linked.value as ink.stroh.stfuok.playlistservice.core.port.outbound.LinkedChannel

        assertEquals("UC-stfu-ok-mock" to "stfu-ok Testkanal (Mock)", value.youTubeChannelId to value.title)
    }

    @Test
    fun theChannelHasThreePlaylistsAndOnlyTheyAreKnown() {
        val playlists = (1..3).map { PlaylistInfo("PL-stfu-ok-mock-$it", "Testplaylist $it") }

        assertEquals(YouTubeResult.Ok(playlists), youTube.playlists(channel))
        assertEquals(YouTubeResult.Ok(playlists[1]), youTube.playlist(channel, "PL-stfu-ok-mock-2"))
        assertNull(assertIs<YouTubeResult.Ok<*>>(youTube.playlist(channel, "PL-other")).value)
    }

    @Test
    fun everyVideoIsKnown() {
        val video = assertIs<YouTubeResult.Ok<*>>(youTube.video(channel, "abc123")).value

        assertEquals("Mock-Video abc123", assertNotNull(video as? ink.stroh.stfuok.playlistservice.core.domain.VideoInfo).title)
    }

    @Test
    fun aPlaylistHoldsAVideoOnlyAfterItWasAdded() {
        val before = youTube.contains(channel, "PL-stfu-ok-mock-1", "abc123")
        val added = youTube.add(channel, "PL-stfu-ok-mock-1", "abc123")

        assertEquals(YouTubeResult.Ok(false), before)
        assertEquals(YouTubeResult.Ok(Unit), added)
        assertEquals(YouTubeResult.Ok(true), youTube.contains(channel, "PL-stfu-ok-mock-1", "abc123"))
        assertEquals(YouTubeResult.Ok(false), youTube.contains(channel, "PL-stfu-ok-mock-2", "abc123"))
    }
}
