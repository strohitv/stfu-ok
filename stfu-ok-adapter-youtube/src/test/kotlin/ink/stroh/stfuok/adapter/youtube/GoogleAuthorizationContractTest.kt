package ink.stroh.stfuok.adapter.youtube

import ink.stroh.stfuok.testkit.AuthorizationPortContract
import ink.stroh.stfuok.testkit.InMemoryCredentialStore
import java.time.Duration

class GoogleAuthorizationContractTest : AuthorizationPortContract() {
    private val google = FakeGoogle(channel, mailAddress)

    override fun createPort() = GoogleAuthorization(
        { ClientLookup.Configured(GoogleClient("id-1", "secret-1")) },
        InMemoryCredentialStore(),
        google,
        GoogleTimeouts(Duration.ofSeconds(20), Duration.ofSeconds(60)),
    )

    override fun consentInBrowser(authorizationUrl: String) = google.consentInBrowser(authorizationUrl)

    override fun consentWithoutRedirect(authorizationUrl: String) = google.redirectAfterConsent(authorizationUrl)
}
