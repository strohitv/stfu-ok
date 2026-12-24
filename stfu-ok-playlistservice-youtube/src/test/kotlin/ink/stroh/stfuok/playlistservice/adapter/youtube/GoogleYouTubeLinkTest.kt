package ink.stroh.stfuok.playlistservice.adapter.youtube

import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest
import ink.stroh.stfuok.playlistservice.core.port.outbound.LinkedChannel
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import ink.stroh.stfuok.playlistservice.testkit.InMemoryTokenStore
import ink.stroh.stfuok.playlistservice.testkit.MutableClock
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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


    /** PS4 test 14 (P7): no failure text of a sign-in holds the code, the verifier, a token or the client secret. */
    @ParameterizedTest
    @ValueSource(strings = ["refused code", "dropped connection", "token endpoint 503", "no refresh token", "no youtube scope", "no channel", "channel list 500"])
    fun `no failure text of a sign-in holds a secret`(script: String) {
        when (script) {
            "refused code" -> google.tokenAnswers += 400 to """{"error":"invalid_grant","error_description":"Bad Request"}"""
            "dropped connection" -> google.tokenAnswers += 0 to ""
            "token endpoint 503" -> google.tokenAnswers += 503 to """{"error":"internal_failure"}"""
            "no refresh token" -> google.codeRefreshToken = null
            "no youtube scope" -> google.grantedScope = "openid"
            "no channel" -> google.channel = null
            "channel list 500" -> google.answers += FakeServiceGoogle.error(500, "backendError")
        }

        val reason = failure().reason

        (google.accessTokens + listOf("code-1", "verifier-1", "1//refresh-from-code", "secret-1")).forEach { secret ->
            assertFalse(secret in reason, reason)
        }
    }
}
