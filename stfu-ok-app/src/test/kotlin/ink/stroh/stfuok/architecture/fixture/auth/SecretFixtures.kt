package ink.stroh.stfuok.architecture.fixture.auth

/** Fixture: the generated toString of a data class prints the token. */
data class SignInResult(val accountName: String, val refreshToken: String)

/** Fixture: a hand-written toString that prints the client secret. */
class ClientConfig(val clientId: String, private val clientSecret: String) {
    override fun toString() = "ClientConfig($clientId, $clientSecret)"
}

/** Fixture: the generated toString of a value class prints the token. */
@JvmInline
value class AccessToken(val value: String)

/** Fixture: a toString that leaves the password out. */
data class SignInRequest(val user: String, val password: String) {
    override fun toString() = "SignInRequest(user=$user, password=***)"
}

/** Fixture: a data class without secrets. */
data class UploadInfo(val title: String)

/** Fixture: the generated toString of a data class prints the access key of the playlist service (PS6 P3). */
data class ServiceLogin(val address: String, val accessKey: String)
