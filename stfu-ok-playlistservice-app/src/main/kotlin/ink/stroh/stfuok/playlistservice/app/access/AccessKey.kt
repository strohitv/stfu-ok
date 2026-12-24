package ink.stroh.stfuok.playlistservice.app.access

import ink.stroh.stfuok.playlistservice.adapter.credentials.OwnerOnlyFiles
import ink.stroh.stfuok.playlistservice.app.start.ServiceStartException
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/**
 * PS5 P7, DEC Q278: the key every API call needs, in the owner-only file "access-key" of the instance folder. The user
 * copies it into stfu-ok; it is never logged.
 */
class AccessKey private constructor(private val file: Path, @Volatile private var key: String) {

    /** Compares in constant time, so the answer time tells nothing about the key. */
    fun matches(candidate: String?): Boolean =
        candidate != null && MessageDigest.isEqual(candidate.toByteArray(), key.toByteArray())

    /** A new key, written to the file; the old one stops working at once (P7). */
    @Synchronized
    fun renew(): String {
        val renewed = newKey()
        write(file, renewed)
        key = renewed
        return renewed
    }

    override fun toString() = "AccessKey(file=$file)"

    companion object {
        const val FILE_NAME = "access-key"
        private val random = SecureRandom()

        /** The key of [folder]; created at the first start. */
        fun open(folder: Path): AccessKey {
            val file = folder.resolve(FILE_NAME)
            if (Files.exists(file)) return AccessKey(file, read(file))
            val key = newKey()
            write(file, key)
            return AccessKey(file, key)
        }

        /** An unreadable file refuses the start: a silent new key would lock out every client (P7). */
        private fun read(file: Path): String = try {
            Files.readString(file).trim()
        } catch (_: IOException) {
            throw ServiceStartException("The access key file $file cannot be read")
        }

        private fun newKey(): String = ByteArray(32).also(random::nextBytes).let(Base64.getUrlEncoder().withoutPadding()::encodeToString)

        private fun write(file: Path, key: String) {
            Files.createDirectories(file.parent)
            val temporary = OwnerOnlyFiles.createTemporary(file.parent, FILE_NAME)
            Files.writeString(temporary, key + "\n")
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        }
    }
}
