package ink.stroh.stfuok.playlistservice.adapter.youtube

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import ink.stroh.stfuok.playlistservice.testkit.InMemoryTokenStore
import ink.stroh.stfuok.playlistservice.testkit.MutableClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** PS4 test 15: explicit timeouts on every call, and no retries beyond one refresh after a 401 (P8). */
class GoogleYouTubeRequestTest {
    private val google = FakeServiceGoogle()
    private val tokens = InMemoryTokenStore().also { it.save(CHANNEL, "1//refresh-1") }
    private val youTube = GoogleYouTube(ServiceGoogleClient("id-1", "secret-1"), tokens, google, MutableClock())

    @Test
    fun `every call carries a connect timeout of 20 s and a read timeout of 60 s`() {
        youTube.link(LinkRequest("code-1", "verifier-1", "http://127.0.0.1:50123/"))
        youTube.video(CHANNEL, "video000001")
        youTube.add(CHANNEL, "PLaaaaaaaaaaaa", "video000001")

        assertEquals(5, google.timeouts.size)
        assertEquals(setOf(20_000 to 60_000), google.timeouts.toSet())
    }

    @Test
    fun `a refused access token is refreshed once and the call repeated once`() {
        youTube.video(CHANNEL, "video000001")
        google.answers += FakeServiceGoogle.error(401, "authError")

        val result = youTube.video(CHANNEL, "video000001")

        assertIs<YouTubeResult.Ok<*>>(result, "$result")
        assertEquals(2, google.tokenForms.size)
        assertEquals("Bearer ya29.access-2", google.authorizations.last())
    }

    @Test
    fun `a second refusal after the refresh needs a new sign-in`() {
        google.answers += listOf(FakeServiceGoogle.error(401, "authError"), FakeServiceGoogle.error(401, "authError"), FakeServiceGoogle.error(401, "authError"))

        val failure = assertIs<YouTubeResult.Failed>(youTube.video(CHANNEL, "video000001"))

        assertEquals(YouTubeResult.Kind.REVOKED, failure.kind)
        assertEquals(2, google.tokenForms.size)
        assertEquals(2, google.calls.size)
    }

    private companion object {
        val CHANNEL = ChannelId(7)
    }
}
