package ink.stroh.stfuok.playlistservice.adapter.youtube

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.Privacy
import ink.stroh.stfuok.playlistservice.core.domain.VideoInfo
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import ink.stroh.stfuok.playlistservice.testkit.InMemoryTokenStore
import ink.stroh.stfuok.playlistservice.testkit.MutableClock
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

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

    private companion object {
        val CHANNEL = ChannelId(7)
    }
}
