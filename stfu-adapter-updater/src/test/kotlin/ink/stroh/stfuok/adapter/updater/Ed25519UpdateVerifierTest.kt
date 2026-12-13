package ink.stroh.stfuok.adapter.updater

import ink.stroh.stfuok.core.port.outbound.UpdateStepResult
import org.junit.jupiter.api.io.TempDir
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.Signature
import java.util.Base64
import java.util.HexFormat
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * DEC Q123, Q124: the signature over SHA256SUMS first, then the asset's checksum; a key pair made for the test, the
 * checksum files given by address; results come through the executors, here run at once.
 */
class Ed25519UpdateVerifierTest {
    @TempDir
    lateinit var folder: Path

    private val keys = KeyPairGenerator.getInstance("Ed25519").generateKeyPair()
    private val published = mutableMapOf<String, ByteArray>()
    private val handedOver = mutableListOf<String>()

    private fun verifier(withKey: Boolean = true) = Ed25519UpdateVerifier(
        if (withKey) keys.public else null,
        { location -> published[location] ?: throw IOException("404 $location") },
        { handedOver += "worker"; it.run() },
        { handedOver += "core"; it.run() },
    )

    private val asset: Path by lazy { Files.write(folder.resolve("stfu-ok-1.2.0-windows-x64.msi"), "installer".toByteArray()) }

    private fun sha256(bytes: ByteArray) = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes))

    private fun sign(bytes: ByteArray): String =
        Base64.getEncoder().encodeToString(Signature.getInstance("Ed25519").apply { initSign(keys.private); update(bytes) }.sign())

    private fun publish(sums: String, signature: String = sign(sums.toByteArray())) {
        published["sums"] = sums.toByteArray()
        published["sig"] = (signature + "\n").toByteArray()
    }

    private fun verify(verifier: Ed25519UpdateVerifier = verifier()): UpdateStepResult {
        var result: UpdateStepResult? = null
        verifier.verify(asset.toString(), "sums", "sig") { result = it }
        return result!!
    }

    private val goodSums by lazy { "${sha256("installer".toByteArray())}  stfu-ok-1.2.0-windows-x64.msi\n${sha256("other".toByteArray())}  stfu-ok-1.2.0-macos-aarch64.zip\n" }

    @Test
    fun aSignedMatchingChecksumIsDoneThroughBothExecutors() {
        publish(goodSums)

        assertEquals(UpdateStepResult.Done, verify())
        assertEquals(listOf("worker", "core"), handedOver)
    }

    @Test
    fun theBinaryMarkOfSha256sumIsUnderstood() {
        publish("${sha256("installer".toByteArray()).uppercase()} *stfu-ok-1.2.0-windows-x64.msi\n")

        assertEquals(UpdateStepResult.Done, verify())
    }

    @Test
    fun aSignatureOfOtherContentFails() {
        publish(goodSums, sign("something else".toByteArray()))

        assertEquals(UpdateStepResult.Failed("the signature of SHA256SUMS does not match"), verify())
    }

    @Test
    fun aSignatureThatIsNoBase64Fails() {
        publish(goodSums, "not base64 !!")

        assertEquals(UpdateStepResult.Failed("the signature is no Base64"), verify())
    }

    @Test
    fun anAssetMissingFromTheChecksumsFails() {
        publish("${sha256("other".toByteArray())}  stfu-ok-1.2.0-macos-aarch64.zip\n")

        assertEquals(UpdateStepResult.Failed("stfu-ok-1.2.0-windows-x64.msi is not in SHA256SUMS"), verify())
    }

    @Test
    fun anotherChecksumFails() {
        publish("${sha256("tampered".toByteArray())}  stfu-ok-1.2.0-windows-x64.msi\n")

        assertEquals(UpdateStepResult.Failed("the checksum of stfu-ok-1.2.0-windows-x64.msi does not match"), verify())
    }

    @Test
    fun checksumFilesThatCannotBeFetchedFail() {
        assertEquals(UpdateStepResult.Failed("the checksum files cannot be fetched: 404 sums"), verify())
    }

    /** DEC Q124: without a built-in public key nothing counts as verified. */
    @Test
    fun withoutAPublicKeyNothingIsVerified() {
        publish(goodSums)

        assertEquals(UpdateStepResult.Failed("no public key is built in"), verify(verifier(withKey = false)))
    }

    /** The key is read from the PEM text that openssl writes (README). */
    @Test
    fun thePublicKeyIsReadFromPem() {
        val pem = "-----BEGIN PUBLIC KEY-----\n" + Base64.getMimeEncoder(64, "\n".toByteArray()).encodeToString(keys.public.encoded) + "\n-----END PUBLIC KEY-----\n"

        assertEquals(keys.public, Ed25519UpdateVerifier.publicKey(pem))
    }
}
