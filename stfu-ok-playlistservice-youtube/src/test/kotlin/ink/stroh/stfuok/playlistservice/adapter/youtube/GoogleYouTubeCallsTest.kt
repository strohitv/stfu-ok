package ink.stroh.stfuok.playlistservice.adapter.youtube

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistInfo
import ink.stroh.stfuok.playlistservice.core.domain.Privacy
import ink.stroh.stfuok.playlistservice.core.domain.VideoInfo
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import ink.stroh.stfuok.playlistservice.testkit.InMemoryTokenStore
import ink.stroh.stfuok.playlistservice.testkit.MutableClock
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** PS4 tests 7-9: the video, playlist and playlist item calls (P4). */
class GoogleYouTubeCallsTest {
    private val google = FakeServiceGoogle()
    private val tokens = InMemoryTokenStore().also { it.save(CHANNEL, "1//refresh-1") }
    private val youTube = GoogleYouTube(ServiceGoogleClient("id-1", "secret-1"), tokens, google, MutableClock())

    private fun <T> ok(result: YouTubeResult<T>): T = assertIs<YouTubeResult.Ok<T>>(result, "$result").value

    private fun video(id: String, title: String, privacy: String, publishAt: String? = null) {
        val schedule = publishAt?.let { ""","publishAt":"$it"""" }.orEmpty()
        google.videos[id] = """{"id":"$id","snippet":{"title":"$title"},"status":{"privacyStatus":"$privacy"$schedule}}"""
    }

    @Test
    fun `a video gives title, privacy and publication time`() {
        video("video000001", "Erstes Video", "private", "2026-12-30T17:00:00Z")

        val found = ok(youTube.video(CHANNEL, "video000001"))

        assertEquals(VideoInfo("Erstes Video", Privacy.PRIVATE, Instant.parse("2026-12-30T17:00:00Z")), found)
        assertEquals("GET /youtube/v3/videos" to mapOf("id" to "video000001", "part" to "snippet,status"), google.calls.single())
    }

    @Test
    fun `public and unlisted are read, an unknown privacy counts as private`() {
        video("video000001", "Öffentlich", "public")
        video("video000002", "Nicht gelistet", "unlisted")
        video("video000003", "Neu", "membersOnly")

        assertEquals(VideoInfo("Öffentlich", Privacy.PUBLIC, null), ok(youTube.video(CHANNEL, "video000001")))
        assertEquals(VideoInfo("Nicht gelistet", Privacy.UNLISTED, null), ok(youTube.video(CHANNEL, "video000002")))
        assertEquals(Privacy.PRIVATE, ok(youTube.video(CHANNEL, "video000003"))?.privacy)
    }

    @Test
    fun `a video youtube does not list is null`() {
        assertEquals(null, ok(youTube.video(CHANNEL, "video000009")))
    }

    @Test
    fun `a playlist is found by its id and an unknown one is null`() {
        google.playlists += listOf("PLaaaaaaaaaaaa" to "Folgen", "PLbbbbbbbbbbbb" to "Shorts")

        assertEquals(PlaylistInfo("PLbbbbbbbbbbbb", "Shorts"), ok(youTube.playlist(CHANNEL, "PLbbbbbbbbbbbb")))
        assertEquals(null, ok(youTube.playlist(CHANNEL, "PLzzzzzzzzzzzz")))
        assertEquals("GET /youtube/v3/playlists" to mapOf("id" to "PLbbbbbbbbbbbb", "part" to "snippet"), google.calls.first())
    }

    @Test
    fun `the channel's playlists come from all pages in youtube's order`() {
        val playlists = (1..120).map { "PL-%012d".format(it) to "Liste $it" }
        google.playlists += playlists
        google.playlistPageSize = 45

        val found = ok(youTube.playlists(CHANNEL))

        assertEquals(playlists.map { PlaylistInfo(it.first, it.second) }, found)
        assertEquals(3, google.calls.size)
        assertEquals(mapOf("mine" to "true", "part" to "snippet", "maxResults" to "50"), google.calls.first().second)
        assertEquals("45", google.calls[1].second["pageToken"])
    }

    @Test
    fun `a channel without playlists gives an empty list`() {
        assertEquals(emptyList(), ok(youTube.playlists(CHANNEL)))
    }

    @Test
    fun `contains asks for the video in the playlist`() {
        google.contents["PLaaaaaaaaaaaa"] = mutableListOf("video000001")

        assertEquals(true, ok(youTube.contains(CHANNEL, "PLaaaaaaaaaaaa", "video000001")))
        assertEquals(false, ok(youTube.contains(CHANNEL, "PLaaaaaaaaaaaa", "video000002")))
        assertEquals(
            "GET /youtube/v3/playlistItems" to mapOf("part" to "id", "playlistId" to "PLaaaaaaaaaaaa", "videoId" to "video000001"),
            google.calls.first(),
        )
    }

    @Test
    fun `add appends the video without a position`() {
        google.contents["PLaaaaaaaaaaaa"] = mutableListOf("video000001")

        ok(youTube.add(CHANNEL, "PLaaaaaaaaaaaa", "video000002"))

        assertEquals(listOf("video000001", "video000002"), google.contents["PLaaaaaaaaaaaa"]?.toList())
        assertEquals("POST /youtube/v3/playlistItems" to mapOf("part" to "snippet"), google.calls.single())
        val body = google.inserted.single()
        assertTrue(""""kind":"youtube#video"""" in body, body)
        assertFalse("position" in body, body)
    }

    private companion object {
        val CHANNEL = ChannelId(7)
    }
}
