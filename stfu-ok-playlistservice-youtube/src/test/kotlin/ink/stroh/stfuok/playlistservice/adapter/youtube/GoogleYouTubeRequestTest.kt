package ink.stroh.stfuok.playlistservice.adapter.youtube

import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest
import ink.stroh.stfuok.playlistservice.testkit.InMemoryTokenStore
import ink.stroh.stfuok.playlistservice.testkit.MutableClock
import kotlin.test.Test
import kotlin.test.assertEquals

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

    private companion object {
        val CHANNEL = ChannelId(7)
    }
}
