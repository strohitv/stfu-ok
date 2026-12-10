package ink.stroh.stfuok.adapter.youtube

import com.google.api.client.auth.oauth2.StoredCredential
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.outbound.CredentialKey
import ink.stroh.stfuok.testkit.InMemoryCredentialStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** The library's token store on top of the credential store port, never the plain file (spec/05, DEC Q94). */
class CredentialDataStoreTest {

    private val credentials = InMemoryCredentialStore()
    private val channels = CredentialDataStore.forChannels(credentials)

    private fun token(access: String, refresh: String?, expiry: Long?) =
        StoredCredential().setAccessToken(access).setRefreshToken(refresh).setExpirationTimeMilliseconds(expiry)

    @Test
    fun aSavedTokenIsReadAgainAndADeletedOneIsGone() {
        channels.set("UC-channel-1", token("access-1", "refresh-1", 1_765_000_000_000))

        assertEquals(token("access-1", "refresh-1", 1_765_000_000_000), channels.get("UC-channel-1"))
        assertNull(channels.get("UC-unknown"))

        channels.delete("UC-channel-1")

        assertNull(channels.get("UC-channel-1"))
    }

    @Test
    fun aChannelTokenIsItsAccountsEntryAndTheMailTokenAGlobalEntry() {
        val mail = CredentialDataStore.forMail(credentials)

        channels.set("UC-channel-1", token("access-1", "refresh-1", null))
        mail.set(CredentialDataStore.MAIL_USER, token("access-mail", "refresh-mail", null))

        assertNotNull(credentials.load(CredentialKey(AccountId("UC-channel-1"), "google-oauth")))
        assertNotNull(credentials.load(CredentialKey(null, "google-mail")))
        assertEquals(token("access-mail", "refresh-mail", null), mail.get(CredentialDataStore.MAIL_USER))
    }

    @Test
    fun listingOrClearingAllTokensFailsClearly() {
        val calls = listOf<Pair<String, () -> Any?>>(
            "keySet" to { channels.keySet() },
            "values" to { channels.values() },
            "size" to { channels.size() },
            "isEmpty" to { channels.isEmpty() },
            "containsValue" to { channels.containsValue(token("a", null, null)) },
            "clear" to { channels.clear() },
            "getDataStoreFactory" to { channels.dataStoreFactory },
        )

        calls.forEach { (name, call) ->
            val failure = assertFailsWith<UnsupportedOperationException>(name) { call() }
            assertEquals("The credential store cannot list or clear all tokens ($name)", failure.message)
        }
    }
}
