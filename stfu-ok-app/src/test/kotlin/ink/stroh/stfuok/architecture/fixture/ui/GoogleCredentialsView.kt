package ink.stroh.stfuok.architecture.fixture.ui

import com.google.auth.Credentials

/** Fixture: a view must not see Google's auth library. */
class GoogleCredentialsView(val credentials: Credentials)
