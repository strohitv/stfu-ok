package ink.stroh.stfuok.adapter.credentials

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.outbound.CredentialKey
import ink.stroh.stfuok.core.port.outbound.CredentialStore
import ink.stroh.stfuok.core.port.outbound.CredentialStoreException
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.time.Clock
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * The fallback when the OS secure storage is unavailable (DEC Q90): one file, encrypted with a key bound to this
 * machine and OS user ([FileCipher]). Read once, rewritten atomically on every change.
 */
class EncryptedFileCredentialStore(
    private val file: Path,
    identity: () -> MachineIdentity,
    private val clock: Clock,
    private val log: System.Logger,
    private val random: SecureRandom = SecureRandom(),
) : CredentialStore {
    /** Asked only when the file is read or written, so a missing machine id never hinders the OS store. */
    private val machine: MachineIdentity by lazy(identity)
    private val secrets: MutableMap<CredentialKey, String> by lazy { read() }

    @Synchronized
    override fun save(key: CredentialKey, secret: String) {
        write(secrets + (key to secret))
        secrets[key] = secret
    }

    @Synchronized
    override fun load(key: CredentialKey): String? = secrets[key]

    @Synchronized
    override fun delete(key: CredentialKey) {
        if (key in secrets) {
            write(secrets - key)
            secrets.remove(key)
        }
    }

    @Synchronized
    override fun deleteAll(account: AccountId) {
        if (secrets.keys.any { it.account == account }) {
            write(secrets.filterKeys { it.account != account })
            secrets.keys.removeIf { it.account == account }
        }
    }

    private fun read(): MutableMap<CredentialKey, String> {
        if (!Files.exists(file)) return mutableMapOf()
        val sealed = try {
            Files.readAllBytes(file)
        } catch (failure: IOException) {
            throw CredentialStoreException("The credential file $file cannot be read", failure)
        }
        return try {
            decode(FileCipher.open(sealed, machine))
        } catch (_: GeneralSecurityException) {
            setAside()
            mutableMapOf()
        }
    }

    /** DEC Q90: an unreadable file is kept for the user, never overwritten, and the store starts empty. */
    private fun setAside() {
        val target = file.resolveSibling("${file.fileName}.unreadable-${STAMP.format(clock.instant())}")
        Files.move(file, target)
        log.log(
            System.Logger.Level.WARNING,
            "The credential file {0} cannot be decrypted (another machine or user, or damaged); " +
                "it was renamed to {1} and the store starts empty.",
            file, target,
        )
    }

    /** Atomic: a temporary file in the same folder replaces the old file in one move; memory changes only after. */
    private fun write(secrets: Map<CredentialKey, String>) {
        val sealed = FileCipher.seal(encode(secrets), machine, random)
        try {
            val folder = file.toAbsolutePath().parent
            Files.createDirectories(folder)
            val temporary = Files.createTempFile(folder, file.fileName.toString(), ".tmp")
            try {
                Files.write(temporary, sealed)
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            } finally {
                Files.deleteIfExists(temporary)
            }
        } catch (failure: IOException) {
            throw CredentialStoreException("The credential file $file cannot be written", failure)
        }
    }

    private companion object {
        val STAMP: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC)

        fun encode(secrets: Map<CredentialKey, String>): ByteArray {
            val bytes = ByteArrayOutputStream()
            DataOutputStream(bytes).use { out ->
                out.writeInt(secrets.size)
                secrets.forEach { (key, secret) ->
                    out.writeBoolean(key.account != null)
                    key.account?.let { out.writeText(it.value) }
                    out.writeText(key.name)
                    out.writeText(secret)
                }
            }
            return bytes.toByteArray()
        }

        fun decode(bytes: ByteArray): MutableMap<CredentialKey, String> {
            val secrets = mutableMapOf<CredentialKey, String>()
            DataInputStream(ByteArrayInputStream(bytes)).use { input ->
                repeat(input.readInt()) {
                    val account = if (input.readBoolean()) AccountId(input.readText()) else null
                    val name = input.readText()
                    secrets[CredentialKey(account, name)] = input.readText()
                }
            }
            return secrets
        }

        fun DataOutputStream.writeText(text: String) {
            val bytes = text.toByteArray(Charsets.UTF_8)
            writeInt(bytes.size)
            write(bytes)
        }

        fun DataInputStream.readText(): String = String(readNBytes(readInt()), Charsets.UTF_8)
    }
}
