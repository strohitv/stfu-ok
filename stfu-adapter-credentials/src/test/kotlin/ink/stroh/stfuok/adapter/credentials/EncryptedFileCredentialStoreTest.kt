package ink.stroh.stfuok.adapter.credentials

import ink.stroh.stfuok.testkit.CredentialStoreContract
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class EncryptedFileCredentialStoreTest : CredentialStoreContract() {

    @TempDir
    lateinit var folder: Path

    private val file get() = folder.resolve("credentials.enc")

    override fun createStore() = EncryptedFileCredentialStore(file)
}
