package ink.stroh.stfuok.architecture.fixture.ui

import com.google.api.client.auth.oauth2.Credential

/** Fixture: a view must not see the OAuth client library. */
class GoogleSignInView(val credential: Credential)
