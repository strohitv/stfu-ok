package ink.stroh.stfuok.playlistservice.adapter.youtube

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import ink.stroh.stfuok.playlistservice.testkit.InMemoryTokenStore
import ink.stroh.stfuok.playlistservice.testkit.MutableClock
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** PS4 tests 10-12: the refresh token per channel, access tokens in memory (P3). */
class GoogleYouTubeTokensTest {
    private val google = FakeServiceGoogle()
    private val tokens = InMemoryTokenStore().also { it.save(CHANNEL, "1//refresh-1") }
    private val clock = MutableClock()
    private val youTube = GoogleYouTube(ServiceGoogleClient("id-1", "secret-1"), tokens, google, clock)

    @Test
    fun `the first call refreshes with the stored refresh token and sends the new access token`() {
        youTube.video(CHANNEL, "video000001")

        val form = google.tokenForms.single()
        assertEquals("refresh_token", form["grant_type"])
        assertEquals("1//refresh-1", form["refresh_token"])
        assertEquals("id-1", form["client_id"])
        assertEquals("Bearer ya29.access-1", google.authorizations.single())
    }

    @Test
    fun `the access token is used again until it expires`() {
        youTube.video(CHANNEL, "video000001")
        clock.advance(Duration.ofMinutes(30))
        youTube.video(CHANNEL, "video000001")
        clock.advance(Duration.ofMinutes(31))
        youTube.video(CHANNEL, "video000001")

        assertEquals(2, google.tokenForms.size)
        assertEquals(listOf("Bearer ya29.access-1", "Bearer ya29.access-1", "Bearer ya29.access-2"), google.authorizations.toList())
    }

    @Test
    fun `each channel has its own access token`() {
        tokens.save(OTHER, "1//refresh-2")

        youTube.video(CHANNEL, "video000001")
        youTube.video(OTHER, "video000001")
        youTube.video(CHANNEL, "video000001")

        assertEquals(listOf("1//refresh-1", "1//refresh-2"), google.tokenForms.map { it["refresh_token"] })
        assertEquals(listOf("Bearer ya29.access-1", "Bearer ya29.access-2", "Bearer ya29.access-1"), google.authorizations.toList())
    }

    @Test
    fun `a new refresh token from google replaces the stored one`() {
        google.refreshedRefreshToken = "1//refresh-rotated"

        youTube.video(CHANNEL, "video000001")

        assertEquals("1//refresh-rotated", tokens.load(CHANNEL))
    }

    @Test
    fun `a channel linked again drops the cached access token`() {
        youTube.video(CHANNEL, "video000001")
        tokens.save(CHANNEL, "1//refresh-again")

        youTube.video(CHANNEL, "video000001")

        assertEquals(listOf("1//refresh-1", "1//refresh-again"), google.tokenForms.map { it["refresh_token"] })
        assertEquals("Bearer ya29.access-2", google.authorizations.last())
    }

    @Test
    fun `without a stored token the channel needs a new sign-in and google is not called`() {
        val failure = assertIs<YouTubeResult.Failed>(youTube.video(ChannelId(99), "video000001"))

        assertEquals(YouTubeResult.Kind.REVOKED, failure.kind)
        assertTrue("no sign-in stored" in failure.reason, failure.reason)
        assertEquals(emptyList(), google.requests.toList())
    }

    private companion object {
        val CHANNEL = ChannelId(7)
        val OTHER = ChannelId(8)
    }
}
