package ink.stroh.stfuok.playlistservice.client

import kotlin.test.Test
import kotlin.test.assertTrue

/** PS6 P5 (1), DEC Q307: the system trust is the Java runtime's trust store with the public CAs. */
class SystemTrustTest {
    @Test
    fun theRuntimeTrustHoldsThePublicCasIncludingLetsEncrypt() {
        val issuers = SystemTrust.runtime().acceptedIssuers.map { it.subjectX500Principal.name }

        assertTrue(issuers.any { "ISRG Root X1" in it }, "Let's Encrypt's root is missing")
    }
}
