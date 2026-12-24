package ink.stroh.stfuok.playlistservice.adapter.youtube

import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest
import ink.stroh.stfuok.playlistservice.core.port.outbound.LinkedChannel
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import ink.stroh.stfuok.playlistservice.testkit.InMemoryTokenStore
import ink.stroh.stfuok.playlistservice.testkit.MutableClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** PS4 tests 5 and 6: the code exchange of a sign-in made in the window (P5, DEC Q279, Q280). */
class GoogleYouTubeLinkTest {
    private val google = FakeServiceGoogle()
    private val youTube = GoogleYouTube(ServiceGoogleClient("id-1", "secret-1"), InMemoryTokenStore(), google, MutableClock())
    private val request = LinkRequest("code-1", "verifier-1", "http://127.0.0.1:50123/")

    private fun failure(): YouTubeResult.Failed = assertIs<YouTubeResult.Failed>(youTube.link(request))

    @Test
    fun `the token request carries code, verifier, redirect uri and the client data`() {
        youTube.link(request)

        val form = google.tokenForms.single()
        assertEquals("authorization_code", form["grant_type"])
        assertEquals("code-1", form["code"])
        assertEquals("verifier-1", form["code_verifier"])
        assertEquals("http://127.0.0.1:50123/", form["redirect_uri"])
        assertEquals("id-1", form["client_id"])
        assertEquals("secret-1", form["client_secret"])
    }

    @Test
    fun `the answer gives the signed-in channel and the refresh token as credential`() {
        google.channel = "UC-linked" to "Mein Kanal"

        val linked = assertIs<YouTubeResult.Ok<LinkedChannel>>(youTube.link(request)).value

        assertEquals("UC-linked", linked.youTubeChannelId)
        assertEquals("Mein Kanal", linked.title)
        assertEquals("1//refresh-from-code", linked.credential)
        assertEquals("GET /youtube/v3/channels?mine=true&part=snippet", google.requests.last())
        assertEquals("Bearer ${google.accessTokens.single()}", google.authorizations.single())
    }
    @Test
    fun `a refused code fails permanently`() {
        google.tokenAnswers += 400 to """{"error":"invalid_grant","error_description":"Bad Request"}"""

        val failure = failure()

        assertEquals(YouTubeResult.Kind.PERMANENT, failure.kind)
        assertTrue("invalid_grant" in failure.reason, failure.reason)
    }

    @Test
    fun `an answer without a refresh token fails permanently`() {
        google.codeRefreshToken = null

        val failure = failure()

        assertEquals(YouTubeResult.Kind.PERMANENT, failure.kind)
        assertTrue("offline access missing" in failure.reason, failure.reason)
    }

    @Test
    fun `a sign-in without the youtube permission fails permanently`() {
        google.grantedScope = "openid email"

        val failure = failure()

        assertEquals(YouTubeResult.Kind.PERMANENT, failure.kind)
        assertTrue("YouTube permission not granted" in failure.reason, failure.reason)
    }

    @Test
    fun `a google account without a channel fails permanently`() {
        google.channel = null

        val failure = failure()

        assertEquals(YouTubeResult.Kind.PERMANENT, failure.kind)
        assertTrue("no YouTube channel" in failure.reason, failure.reason)
    }

    @Test
    fun `a dropped connection at the token endpoint is temporary`() {
        google.tokenAnswers += 0 to ""

        assertEquals(YouTubeResult.Kind.TEMPORARY, failure().kind)
    }

    @Test
    fun `a server error at the token endpoint is temporary`() {
        google.tokenAnswers += 503 to """{"error":"internal_failure"}"""

        assertEquals(YouTubeResult.Kind.TEMPORARY, failure().kind)
    }

}
