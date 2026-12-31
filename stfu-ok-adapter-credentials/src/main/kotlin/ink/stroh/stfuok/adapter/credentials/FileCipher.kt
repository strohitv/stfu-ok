package ink.stroh.stfuok.adapter.credentials

import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KDF
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.HKDFParameterSpec

/**
 * The fallback file's encryption (DEC Q90): AES-256-GCM with a key derived by HKDF-SHA256 from the machine id and
 * the OS user name. Layout: magic, salt, nonce, cipher text with tag; the magic is authenticated too.
 */
internal object FileCipher {
    private val MAGIC = "STFUCRD1".toByteArray(Charsets.US_ASCII)
    private val INFO = "stfu-ok credentials v1".toByteArray(Charsets.US_ASCII)
    private const val SALT_SIZE = 16
    private const val NONCE_SIZE = 12
    private const val TAG_BITS = 128

    fun seal(plain: ByteArray, identity: MachineIdentity, random: SecureRandom): ByteArray {
        val salt = ByteArray(SALT_SIZE).also(random::nextBytes)
        val nonce = ByteArray(NONCE_SIZE).also(random::nextBytes)
        val cipher = cipher(Cipher.ENCRYPT_MODE, key(identity, salt), nonce)
        return MAGIC + salt + nonce + cipher.doFinal(plain)
    }

    /** Throws [GeneralSecurityException] when the content was not sealed with this [identity] or is damaged. */
    fun open(sealed: ByteArray, identity: MachineIdentity): ByteArray {
        val header = MAGIC.size + SALT_SIZE + NONCE_SIZE
        if (sealed.size < header || !sealed.copyOf(MAGIC.size).contentEquals(MAGIC)) {
            throw GeneralSecurityException("not a stfu-ok credential file")
        }
        val salt = sealed.copyOfRange(MAGIC.size, MAGIC.size + SALT_SIZE)
        val nonce = sealed.copyOfRange(MAGIC.size + SALT_SIZE, header)
        return cipher(Cipher.DECRYPT_MODE, key(identity, salt), nonce).doFinal(sealed, header, sealed.size - header)
    }

    private fun cipher(mode: Int, key: SecretKey, nonce: ByteArray): Cipher =
        Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, key, GCMParameterSpec(TAG_BITS, nonce))
            updateAAD(MAGIC)
        }

    private fun key(identity: MachineIdentity, salt: ByteArray): SecretKey {
        val material = "${identity.machineId}\n${identity.userName}".toByteArray(Charsets.UTF_8)
        val parameters = HKDFParameterSpec.ofExtract().addIKM(material).addSalt(salt).thenExpand(INFO, 32)
        return KDF.getInstance("HKDF-SHA256").deriveKey("AES", parameters)
    }
}
