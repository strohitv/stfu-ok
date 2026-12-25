package ink.stroh.stfuok.oauth

import java.net.URI
import java.net.URLDecoder
import kotlin.test.Test
import kotlin.test.assertEquals

/** PS7a item 7, P4: the address of Google's consent page for a sign-in from the desktop. */
class ConsentAddressTest {
    @Test
    fun theAddressHoldsEveryParameterUrlEncoded() {
        val address = URI(
            ConsentAddress.of(
                clientId = "id 1.apps.googleusercontent.com",
                redirectUri = "http://127.0.0.1:50123",
                scope = "https://www.googleapis.com/auth/youtube",
                challenge = "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM",
                state = "state&1",
            ),
        )

        assertEquals("https://accounts.google.com/o/oauth2/v2/auth", "${address.scheme}://${address.host}${address.path}")
        val parameters = address.rawQuery.split("&").associate { it.substringBefore("=") to URLDecoder.decode(it.substringAfter("="), Charsets.UTF_8) }
        assertEquals(
            mapOf(
                "client_id" to "id 1.apps.googleusercontent.com",
                "redirect_uri" to "http://127.0.0.1:50123",
                "response_type" to "code",
                "scope" to "https://www.googleapis.com/auth/youtube",
                "code_challenge" to "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM",
                "code_challenge_method" to "S256",
                "state" to "state&1",
                "access_type" to "offline",
                "prompt" to "consent",
            ),
            parameters,
        )
    }
}
