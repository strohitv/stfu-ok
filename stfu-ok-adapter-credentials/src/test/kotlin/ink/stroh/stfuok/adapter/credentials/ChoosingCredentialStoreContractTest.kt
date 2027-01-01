package ink.stroh.stfuok.adapter.credentials

import ink.stroh.stfuok.core.port.outbound.CredentialStoreException
import ink.stroh.stfuok.testkit.CredentialStoreContract
import ink.stroh.stfuok.testkit.InMemoryCredentialStore
import ink.stroh.stfuok.testkit.RecordingLogger
import org.junit.jupiter.api.Nested

/** The choosing store fulfils the contract with the OS store and in a fallback run. */
class ChoosingCredentialStoreContractTest {

    @Nested
    inner class WithTheOsStore : CredentialStoreContract() {
        override fun createStore() = ChoosingCredentialStore({ InMemoryCredentialStore() }, InMemoryCredentialStore(), RecordingLogger())
    }

    @Nested
    inner class InAFallbackRun : CredentialStoreContract() {
        override fun createStore() =
            ChoosingCredentialStore({ throw CredentialStoreException("no keyring") }, InMemoryCredentialStore(), RecordingLogger())
    }
}
