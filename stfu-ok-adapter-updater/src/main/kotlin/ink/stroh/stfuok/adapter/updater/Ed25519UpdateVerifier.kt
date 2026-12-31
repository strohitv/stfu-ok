package ink.stroh.stfuok.adapter.updater

import ink.stroh.stfuok.core.port.outbound.UpdateStepResult
import ink.stroh.stfuok.core.port.outbound.UpdateVerifier
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.PublicKey
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import java.util.HexFormat

/**
 * Checks an update with the JDK's Ed25519 (DEC Q123, Q124): first the signature (Base64) over SHA256SUMS with the
 * built-in [publicKey], then the SHA-256 of the downloaded file against its line there. [fetch] reads the two small
 * files; the work runs on [worker], the result is reported on [core] (DEC J1).
 */
class Ed25519UpdateVerifier(
    private val publicKey: PublicKey?,
    private val fetch: (String) -> ByteArray,
    private val worker: (Runnable) -> Unit,
    private val core: (Runnable) -> Unit,
) : UpdateVerifier {

    override fun verify(file: String, checksum: String, signature: String, done: (UpdateStepResult) -> Unit) {
        worker(Runnable {
            val result = try {
                check(Path.of(file), checksum, signature)
            } catch (e: Exception) {
                UpdateStepResult.Failed("${e.javaClass.simpleName}: ${e.message}")
            }
            core(Runnable { done(result) })
        })
    }

    private fun check(file: Path, checksum: String, signature: String): UpdateStepResult {
        val key = publicKey ?: return UpdateStepResult.Failed("no public key is built in")
        val (sums, signed) = try {
            fetch(checksum) to fetch(signature)
        } catch (e: IOException) {
            return UpdateStepResult.Failed("the checksum files cannot be fetched: ${e.message}")
        }
        val signatureBytes = try {
            Base64.getDecoder().decode(String(signed).trim())
        } catch (_: IllegalArgumentException) {
            return UpdateStepResult.Failed("the signature is no Base64")
        }
        val valid = Signature.getInstance(ALGORITHM).run {
            initVerify(key)
            update(sums)
            runCatching { verify(signatureBytes) }.getOrDefault(false)
        }
        if (!valid) return UpdateStepResult.Failed("the signature of SHA256SUMS does not match")
        val name = file.fileName.toString()
        val expected = String(sums).lines().map { it.trim() }.firstNotNullOfOrNull { line ->
            val parts = line.split(Regex("\\s+"), limit = 2)
            parts.takeIf { it.size == 2 && it[1].removePrefix("*") == name }?.get(0)
        } ?: return UpdateStepResult.Failed("$name is not in SHA256SUMS")
        val actual = Files.newInputStream(file).use { input ->
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(BUFFER)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
            HexFormat.of().formatHex(digest.digest())
        }
        return if (actual.equals(expected, ignoreCase = true)) UpdateStepResult.Done else UpdateStepResult.Failed("the checksum of $name does not match")
    }

    companion object {
        private const val ALGORITHM = "Ed25519"
        private const val BUFFER = 1 shl 16

        /** The public key from the PEM text that `openssl pkey -pubout` writes. */
        fun publicKey(pem: String): PublicKey {
            val base64 = pem.lines().filterNot { it.startsWith("-----") }.joinToString("").trim()
            return KeyFactory.getInstance(ALGORITHM).generatePublic(X509EncodedKeySpec(Base64.getDecoder().decode(base64)))
        }
    }
}
