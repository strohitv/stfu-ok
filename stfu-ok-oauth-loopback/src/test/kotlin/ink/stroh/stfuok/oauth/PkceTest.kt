package ink.stroh.stfuok.oauth

import java.security.SecureRandom
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** PS7a item 6, P4: PKCE with S256 (RFC 7636). */
class PkceTest {
    @Test
    fun theChallengeIsTheBase64urlSha256OfTheVerifierWithoutPadding() {
        assertEquals("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM", Pkce.challenge("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"))
    }

    @Test
    fun aVerifierHas64UnreservedCharactersAndDiffersEachTime() {
        val random = SecureRandom()
        val first = Pkce.verifier(random)

        assertEquals(64, first.length)
        assertTrue(first.all { it.isLetterOrDigit() && it.code < 128 || it in "-._~" }, first)
        assertNotEquals(first, Pkce.verifier(random))
    }
}
