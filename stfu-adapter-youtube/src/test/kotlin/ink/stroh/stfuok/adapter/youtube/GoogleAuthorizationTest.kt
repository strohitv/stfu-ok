package ink.stroh.stfuok.adapter.youtube

import ink.stroh.stfuok.core.domain.SignInKind
import ink.stroh.stfuok.core.port.outbound.SignInListener
import ink.stroh.stfuok.core.port.outbound.SignInOutcome
import ink.stroh.stfuok.core.port.outbound.SignInStart
import ink.stroh.stfuok.core.port.outbound.SignedInChannel
import ink.stroh.stfuok.testkit.InMemoryCredentialStore
import ink.stroh.stfuok.testkit.RecordingLogger
import java.net.URI
import java.security.MessageDigest
import java.util.Base64
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.test.fail

/** The Google sign-in beyond the port's contract: the request to Google, failures, sign-out (spec/05, DEC Q94-Q101). */
class GoogleAuthorizationTest {

    private val google = FakeGoogle(SignedInChannel("UC-1", "Channel one", "DE"), "sender@example.com")
    private val credentials = InMemoryCredentialStore()
    private val log = RecordingLogger()
    private var client: ClientLookup = ClientLookup.Configured(GoogleClient("id-1.apps.googleusercontent.com", "secret-1"))
    private val port = GoogleAuthorization({ client }, credentials, google, log = log)
    private val outcomes = LinkedBlockingQueue<SignInOutcome>()
    private val listener = SignInListener { outcomes.add(it) }

    @AfterTest
    fun cancelPending() = port.cancel()

    private fun nextOutcome(): SignInOutcome = outcomes.poll(10, TimeUnit.SECONDS) ?: fail("no sign-in outcome within 10 s")

    private fun started(kind: SignInKind): String = assertIs<SignInStart.Started>(port.start(kind, listener)).authorizationUrl

    private fun query(address: String) = FakeGoogle.parameters(URI(address).rawQuery)

    @Test
    fun theAuthorizationAddressAsksForAnOfflineChannelTokenWithPkce() {
        val address = started(SignInKind.CHANNEL)
        val query = query(address)

        assertTrue(address.startsWith("https://accounts.google.com/o/oauth2/auth?"), address)
        assertEquals("id-1.apps.googleusercontent.com", query["client_id"])
        assertEquals("code", query["response_type"])
        assertTrue(query.getValue("redirect_uri").matches(Regex("http://127\\.0\\.0\\.1:\\d+")), query["redirect_uri"])
        assertEquals("https://www.googleapis.com/auth/youtube", query["scope"])
        assertEquals("offline", query["access_type"])
        assertEquals("consent", query["prompt"])
        assertEquals("S256", query["code_challenge_method"])
        assertTrue(query.getValue("state").length >= 43, "state of 32 random bytes")

        google.consentInBrowser(address)
        nextOutcome()

        val exchange = FakeGoogle.parameters(google.requests.first { it.startsWith("POST ${FakeGoogle.TOKEN_URL}") }.substringAfterLast(' '))
        val challenge = Base64.getUrlEncoder().withoutPadding()
            .encodeToString(MessageDigest.getInstance("SHA-256").digest(exchange.getValue("code_verifier").toByteArray()))
        assertEquals(query["code_challenge"], challenge)
        assertEquals(query["redirect_uri"], exchange["redirect_uri"])
    }

    @Test
    fun theMailSignInAsksOnlyToSendAndForTheAddress() {
        assertEquals("https://www.googleapis.com/auth/gmail.send openid email", query(started(SignInKind.MAIL))["scope"])
    }
}
