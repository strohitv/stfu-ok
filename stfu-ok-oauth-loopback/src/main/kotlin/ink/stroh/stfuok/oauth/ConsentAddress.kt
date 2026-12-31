package ink.stroh.stfuok.oauth

import java.net.URLEncoder

/**
 * PS7a P4: the address of Google's consent page for a sign-in from the desktop with PKCE (S256), a refresh token
 * (access_type offline, prompt consent) and [state] against foreign redirects.
 */
object ConsentAddress {
    private const val ENDPOINT = "https://accounts.google.com/o/oauth2/v2/auth"

    fun of(clientId: String, redirectUri: String, scope: String, challenge: String, state: String): String {
        val parameters = listOf(
            "client_id" to clientId,
            "redirect_uri" to redirectUri,
            "response_type" to "code",
            "scope" to scope,
            "code_challenge" to challenge,
            "code_challenge_method" to "S256",
            "state" to state,
            "access_type" to "offline",
            "prompt" to "consent",
        )
        return parameters.joinToString("&", prefix = "$ENDPOINT?") { (name, value) -> "$name=${URLEncoder.encode(value, Charsets.UTF_8)}" }
    }
}
