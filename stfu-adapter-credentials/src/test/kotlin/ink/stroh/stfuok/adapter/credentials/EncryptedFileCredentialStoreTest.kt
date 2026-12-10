package ink.stroh.stfuok.adapter.credentials

import ink.stroh.stfuok.core.port.outbound.CredentialKey
import ink.stroh.stfuok.testkit.CredentialStoreContract
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EncryptedFileCredentialStoreTest : CredentialStoreContract() {

    @TempDir
    lateinit var folder: Path

    private val file get() = folder.resolve("credentials.enc")

    override fun createStore() = EncryptedFileCredentialStore(file)

    @Test
    fun aNewStoreOnTheSameFileReadsWhatWasSaved() {
        val first = createStore()
        first.save(oauthOfA, "token-of-a")
        first.save(globalPassword, "global")
        first.save(CredentialKey(accountB, "mail"), "mail-of-b")
        first.delete(CredentialKey(accountB, "mail"))

        val second = createStore()

        assertEquals("token-of-a", second.load(oauthOfA))
        assertEquals("global", second.load(globalPassword))
        assertNull(second.load(CredentialKey(accountB, "mail")))
    }
}
