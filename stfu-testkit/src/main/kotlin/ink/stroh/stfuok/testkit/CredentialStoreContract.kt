package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.outbound.CredentialKey
import ink.stroh.stfuok.core.port.outbound.CredentialStore
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Contract every [CredentialStore] must fulfil: the fake, the encrypted file, the OS stores and the store that
 * chooses between them (DEC Q89). A store of a real adapter must start empty for the keys used here.
 */
abstract class CredentialStoreContract {

    protected abstract fun createStore(): CredentialStore

    protected val accountA = AccountId("contract-account-a")
    protected val oauthOfA = CredentialKey(accountA, "google-oauth")
    protected val accountB = AccountId("contract-account-b")
    protected val globalPassword = CredentialKey(null, "contract-password")

    @Test
    fun aSavedSecretIsLoadedAndAnUnknownKeyLoadsNothing() {
        val store = createStore()

        store.save(oauthOfA, "token-of-a")

        assertEquals("token-of-a", store.load(oauthOfA))
        assertNull(store.load(CredentialKey(accountA, "unknown")))
    }

    @Test
    fun deletingRemovesOnlyThatSecretAndDeletingAMissingOneDoesNothing() {
        val store = createStore()
        val mailOfA = CredentialKey(accountA, "mail")
        store.save(oauthOfA, "token-of-a")
        store.save(mailOfA, "mail-of-a")

        store.delete(oauthOfA)
        store.delete(oauthOfA)

        assertNull(store.load(oauthOfA))
        assertEquals("mail-of-a", store.load(mailOfA))
    }

    @Test
    fun deletingAllOfAnAccountKeepsOtherAccountsAndGlobalSecrets() {
        val store = createStore()
        val oauthOfB = CredentialKey(accountB, "google-oauth")
        store.save(oauthOfA, "token-of-a")
        store.save(CredentialKey(accountA, "mail"), "mail-of-a")
        store.save(oauthOfB, "token-of-b")
        store.save(globalPassword, "global")

        store.deleteAll(accountA)

        assertNull(store.load(oauthOfA))
        assertNull(store.load(CredentialKey(accountA, "mail")))
        assertEquals("token-of-b", store.load(oauthOfB))
        assertEquals("global", store.load(globalPassword))
    }
}
