package ink.stroh.stfuok.testkit

class InMemoryCredentialStoreTest : CredentialStoreContract() {
    override fun createStore() = InMemoryCredentialStore()
}
