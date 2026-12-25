package ink.stroh.stfuok.oauth

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/** PKCE with S256 (RFC 7636) for a sign-in from the desktop (PS7a P4); the verifier is never logged. */
object Pkce {
    private const val UNRESERVED = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~"
    private const val LENGTH = 64

    /** A new code verifier: [LENGTH] random unreserved characters. */
    fun verifier(random: SecureRandom = SecureRandom()): String =
        String(CharArray(LENGTH) { UNRESERVED[random.nextInt(UNRESERVED.length)] })

    /** The S256 code challenge of [verifier]: Base64url of its SHA-256, without padding. */
    fun challenge(verifier: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII)))
}
