package ink.stroh.stfuok.architecture.fixture.adapter.youtube

import com.google.api.client.auth.oauth2.Credential

/** Fixture: the YouTube adapter is the one place that uses Google's OAuth client. */
class FixtureOAuthAdapter {
    fun tokenOf(credential: Credential): String? = credential.accessToken
}
