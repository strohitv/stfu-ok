package ink.stroh.stfuok.adapter.youtube

import com.google.api.client.googleapis.json.GoogleJsonResponseException
import com.google.api.client.http.HttpRequestInitializer
import com.google.api.services.youtube.YouTube
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.SignInKind
import ink.stroh.stfuok.core.port.outbound.SignInListener
import ink.stroh.stfuok.core.port.outbound.SignInOutcome
import ink.stroh.stfuok.core.port.outbound.SignInStart
import ink.stroh.stfuok.core.port.outbound.SignedInChannel
import ink.stroh.stfuok.testkit.InMemoryCredentialStore
import ink.stroh.stfuok.testkit.RecordingLogger
import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.security.MessageDigest
import java.time.Duration
import java.util.Base64
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

/** The Google sign-in beyond the port's contract: the request to Google, failures, sign-out (spec/05, DEC Q94-Q101). */
class GoogleAuthorizationTest {

    private val google = FakeGoogle(SignedInChannel("UC-1", "Channel one", "DE"), "sender@example.com")
    private val credentials = InMemoryCredentialStore()
    private val log = RecordingLogger()
    private var client: ClientLookup = ClientLookup.Configured(GoogleClient("id-1.apps.googleusercontent.com", "secret-1"))
    private val port = GoogleAuthorization({ client }, credentials, google, GoogleTimeouts(Duration.ofSeconds(20), Duration.ofSeconds(60)), log = log)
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

    private fun receiverIsClosed(address: String) {
        val redirect = query(address).getValue("redirect_uri")
        assertFailsWith<IOException> {
            HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI("$redirect/?state=x&code=late")).build(), HttpResponse.BodyHandlers.discarding())
        }
    }

    @Test
    fun aSignInThatFailsEndsWithItsReasonAndClosesTheReceiver() {
        fun endOf(prepare: () -> Unit, browser: (String) -> Unit): SignInOutcome {
            prepare()
            val address = started(SignInKind.CHANNEL)
            browser(address)
            return nextOutcome().also { receiverIsClosed(address) }
        }
        fun redirect(address: String, query: String) = HttpClient.newHttpClient().send(
            HttpRequest.newBuilder(URI("${query(address).getValue("redirect_uri")}/?$query")).build(),
            HttpResponse.BodyHandlers.discarding(),
        )

        val denied = endOf({}) { redirect(it, "error=access_denied&state=${query(it)["state"]}") }
        val foreign = endOf({}) { redirect(it, "code=c&state=forged") }
        val noChannel = endOf({ google.channel = null }) { google.consentInBrowser(it) }
        val refused = endOf({ google.tokenFailure = 400 to """{"error":"invalid_grant"}""" }) { google.consentInBrowser(it) }
        val offline = endOf({ google.offline = true }) { google.consentInBrowser(it) }

        assertEquals(SignInOutcome.Denied, denied)
        assertEquals(SignInOutcome.Failed("the redirect has a foreign state"), foreign)
        assertEquals(SignInOutcome.NoChannel, noChannel)
        assertTrue(assertIs<SignInOutcome.Failed>(refused).reason.contains("invalid_grant"), refused.toString())
        assertEquals(SignInOutcome.Failed("SocketTimeoutException: Read timed out"), offline)
    }

    @Test
    fun withoutAClientTheSignInIsNotConfigured() {
        client = ClientLookup.NotConfigured("no client")

        assertEquals(SignInStart.NotConfigured("no client"), port.start(SignInKind.CHANNEL, listener))
        assertTrue(google.requests.isEmpty())
    }

    private fun signedIn(kind: SignInKind) {
        google.consentInBrowser(started(kind))
        when (val outcome = nextOutcome()) {
            is SignInOutcome.ChannelAuthorized -> port.keep(outcome.grant)
            is SignInOutcome.MailAuthorized -> port.keep(outcome.grant)
            else -> fail("not authorized: $outcome")
        }
    }

    @Test
    fun aFailedRevocationIsLoggedAndTheTokenIsDeletedAnyway() {
        signedIn(SignInKind.CHANNEL)
        signedIn(SignInKind.MAIL)
        google.revokeStatus = 503

        port.signOut(AccountId("UC-1"))
        google.offline = true
        port.signOutMail()

        assertFalse(port.isAuthorized(AccountId("UC-1")))
        assertNull(port.mailLogin())
        assertEquals(
            listOf(
                "WARNING Revoking a token at Google failed, it is deleted here anyway: HttpResponseException 503",
                "WARNING Revoking a token at Google failed, it is deleted here anyway: SocketTimeoutException",
            ),
            log.entries,
        )
    }

    @Test
    fun signingOutRevokesTheRefreshTokenAndWithoutATokenGoogleIsNotCalled() {
        signedIn(SignInKind.CHANNEL)

        port.signOut(AccountId("UC-1"))
        val calls = google.requests.size
        port.signOut(AccountId("UC-1"))
        port.signOutMail()

        assertEquals("POST ${FakeGoogle.REVOKE_URL} token=refresh-code-1", google.requests.last())
        assertEquals(calls, google.requests.size)
    }

    private fun ownChannelId(youTube: YouTube): String = youTube.channels().list(listOf("snippet")).setMine(true).execute().items.first().id

    @Test
    fun aCallWithoutStoredTokenNeedsAuthorizationAndDoesNotReachGoogle() {
        assertEquals(GoogleCall.AuthorizationRequired("no token stored"), port.withYouTube(AccountId("UC-1"), ::ownChannelId))
        assertTrue(google.requests.isEmpty())
    }

    private fun expireTheStoredToken() {
        val tokens = CredentialDataStore.forChannels(credentials)
        tokens.set("UC-1", tokens.get("UC-1")!!.setExpirationTimeMilliseconds(0))
    }

    @Test
    fun anExpiredTokenIsRefreshedBeforeTheCallAndSavedAgain() {
        signedIn(SignInKind.CHANNEL)
        expireTheStoredToken()

        assertEquals(GoogleCall.Done("UC-1"), port.withYouTube(AccountId("UC-1"), ::ownChannelId))

        val stored = CredentialDataStore.forChannels(credentials).get("UC-1")!!
        assertEquals("access-refreshed", stored.accessToken)
        assertEquals("refresh-code-1", stored.refreshToken)
        assertTrue(google.requests.any { it.startsWith("POST ${FakeGoogle.TOKEN_URL} grant_type=refresh_token&refresh_token=refresh-code-1") }, google.requests.toString())
    }

    @Test
    fun aRefusedRefreshNeedsAuthorizationAgain() {
        signedIn(SignInKind.CHANNEL)
        expireTheStoredToken()
        google.tokenFailure = 400 to """{"error":"invalid_grant","error_description":"Token has been expired or revoked."}"""

        assertEquals(GoogleCall.AuthorizationRequired("Google refused the token: invalid_grant"), port.withYouTube(AccountId("UC-1"), ::ownChannelId))
    }

    @Test
    fun aNetworkFailureDuringACallIsTemporary() {
        signedIn(SignInKind.CHANNEL)
        google.offline = true

        assertEquals(GoogleCall.Temporary("SocketTimeoutException: Read timed out"), port.withYouTube(AccountId("UC-1"), ::ownChannelId))
    }

    /** Quota and invalid requests are mapped by the calling adapter (E4), never retried as network failures. */
    @Test
    fun anErrorAnswerOfTheApiIsLeftToTheCaller() {
        signedIn(SignInKind.CHANNEL)
        google.channelsFailure = 403 to """{"error":{"code":403,"errors":[{"reason":"quotaExceeded"}]}}"""

        val failure = assertFailsWith<GoogleJsonResponseException> { port.withYouTube(AccountId("UC-1"), ::ownChannelId) }

        assertEquals("quotaExceeded", failure.details.errors.first().reason)
    }

    /** DEC A5: the mail login's token follows the same rules as a channel's. */
    @Test
    fun theMailTokenIsRefreshedAndSavedLikeAChannelToken() {
        signedIn(SignInKind.MAIL)
        val mailTokens = CredentialDataStore.forMail(credentials)
        mailTokens.set(CredentialDataStore.MAIL_USER, mailTokens.get(CredentialDataStore.MAIL_USER)!!.setExpirationTimeMilliseconds(0))

        val call = port.withMail { credential -> credential.refreshToken() }

        assertEquals(GoogleCall.Done(true), call)
        assertEquals("access-refreshed", mailTokens.get(CredentialDataStore.MAIL_USER)!!.accessToken)
    }

    @Test
    fun everyCallToGoogleHasTheConfiguredTimeouts() {
        val timed = GoogleAuthorization({ client }, credentials, google, GoogleTimeouts(Duration.ofSeconds(5), Duration.ofSeconds(7)))
        val address = assertIs<SignInStart.Started>(timed.start(SignInKind.CHANNEL, listener)).authorizationUrl
        google.consentInBrowser(address)
        timed.keep(assertIs<SignInOutcome.ChannelAuthorized>(nextOutcome()).grant)
        expireTheStoredToken()
        timed.withYouTube(AccountId("UC-1"), ::ownChannelId)
        timed.signOut(AccountId("UC-1"))

        assertEquals(5, google.timeouts.size, google.requests.toString())
        assertEquals(setOf(5_000 to 7_000), google.timeouts.toSet())
    }

    @Test
    fun theDefaultTimeoutsAreTwentySecondsToConnectAndSixtyToRead() {
        assertEquals(GoogleTimeouts(Duration.ofSeconds(20), Duration.ofSeconds(60)), GoogleTimeouts())
    }

    /** The receiver's server thread must not keep the app alive after it closed. */
    @Test
    fun closingCancelsAPendingSignInAndClosesTheReceiver() {
        val address = started(SignInKind.CHANNEL)

        port.close()

        assertEquals(SignInOutcome.Cancelled, nextOutcome())
        receiverIsClosed(address)
    }

    /** E4a: the upload adds its retries to every request of a call, after the token and the timeouts are set. */
    @Test
    fun anExtraInitializerRunsOnEveryRequestAfterTheTokenAndTheTimeouts() {
        signedIn(SignInKind.CHANNEL)
        val seen = mutableListOf<String>()
        val extra = HttpRequestInitializer { request ->
            seen += "${request.unsuccessfulResponseHandler?.javaClass?.simpleName} ${request.readTimeout}"
        }

        port.withYouTube(AccountId("UC-1"), extra) { youTube -> ownChannelId(youTube) + ownChannelId(youTube) }

        assertEquals(listOf("Credential 60000", "Credential 60000"), seen)
    }
}
