package ink.stroh.stfuok.adapter.youtube

import com.google.api.client.auth.oauth2.StoredCredential
import ink.stroh.stfuok.core.port.outbound.SignedInChannel
import ink.stroh.stfuok.testkit.InMemoryCredentialStore
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Sending a MIME message through the Gmail API with the global mail login (analysis/03 G1, DEC Q97, Q111). */
class GmailSenderTest {

    private val google = FakeGoogle(SignedInChannel("UC-1", "Channel one", "DE"), "sender@example.com")
    private val credentials = InMemoryCredentialStore().also { store ->
        CredentialDataStore.forMail(store).set(
            CredentialDataStore.MAIL_USER,
            StoredCredential().setAccessToken("mail-access").setRefreshToken("mail-refresh").setExpirationTimeMilliseconds(Long.MAX_VALUE / 2),
        )
    }
    private val client = ClientLookup.Configured(GoogleClient("id-1.apps.googleusercontent.com", "secret-1"))
    private val sender = GmailSender(GoogleAuthorization({ client }, credentials, google, GoogleTimeouts(Duration.ofSeconds(20), Duration.ofSeconds(60))))

    @Test
    fun theMessageGoesOutWithTheMailLogin() {
        val raw = "To: me@example.com\r\nSubject: Hallo\r\n\r\nGrüße".toByteArray()

        val failure = sender.send(raw)

        assertNull(failure)
        assertEquals(listOf<Pair<String, String?>>(String(raw) to "Bearer mail-access"), google.sentMails)
    }

    private fun error(status: Int, reason: String, message: String = reason) =
        status to """{"error":{"code":$status,"message":"$message","errors":[{"reason":"$reason","message":"$message"}]}}"""

    /** ADD 7: a failure is only a reason for the log; nothing is thrown and nothing is retried. */
    @Test
    fun failuresBecomeReasonsForTheLog() {
        google.mailAnswers += error(400, "invalidArgument", "Invalid To header")
        google.mailAnswers += error(429, "rateLimitExceeded", "User-rate limit exceeded")
        google.mailAnswers += 0 to ""
        val answered = List(3) { sender.send("x".toByteArray()) }
        CredentialDataStore.forMail(credentials).delete(CredentialDataStore.MAIL_USER)
        val withoutLogin = sender.send("x".toByteArray())

        assertEquals(
            listOf(
                "400 invalidArgument: Invalid To header",
                "429 rateLimitExceeded: User-rate limit exceeded",
                "SocketTimeoutException: Read timed out",
                "mail login: no token stored",
            ),
            answered + withoutLogin,
        )
        assertEquals(emptyList(), google.sentMails)
    }
}
