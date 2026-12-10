package ink.stroh.stfuok.adapter.youtube

import com.google.api.client.auth.oauth2.StoredCredential
import com.google.api.client.json.GenericJson
import com.google.api.client.json.gson.GsonFactory
import com.google.api.client.util.Key
import com.google.api.client.util.store.DataStore
import com.google.api.client.util.store.DataStoreFactory
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.outbound.CredentialKey
import ink.stroh.stfuok.core.port.outbound.CredentialStore

/**
 * The OAuth library's token store on top of the credential store port, one
 * entry per owner (spec/05, DEC Q89, Q94); the library's plain file store is
 * never used. [keyOf] maps the library's user id to the credential entry.
 * StoredCredential's own text shows the tokens: never log a value.
 */
class CredentialDataStore private constructor(
    private val credentials: CredentialStore,
    private val keyOf: (String) -> CredentialKey,
) : DataStore<StoredCredential> {

    override fun get(key: String): StoredCredential? {
        val text = credentials.load(keyOf(key)) ?: return null
        val json = JSON.fromString(text, TokenJson::class.java)
        return StoredCredential()
            .setAccessToken(json.accessToken)
            .setRefreshToken(json.refreshToken)
            .setExpirationTimeMilliseconds(json.expiresAt)
    }

    override fun set(key: String, value: StoredCredential): DataStore<StoredCredential> {
        val json = TokenJson().apply {
            accessToken = value.accessToken
            refreshToken = value.refreshToken
            expiresAt = value.expirationTimeMilliseconds
        }
        credentials.save(keyOf(key), JSON.toString(json))
        return this
    }

    override fun delete(key: String): DataStore<StoredCredential> {
        credentials.delete(keyOf(key))
        return this
    }

    override fun getId(): String = StoredCredential.DEFAULT_DATA_STORE_ID

    override fun getDataStoreFactory(): DataStoreFactory = throw UnsupportedOperationException()

    override fun size(): Int = throw UnsupportedOperationException()

    override fun isEmpty(): Boolean = throw UnsupportedOperationException()

    override fun containsKey(key: String): Boolean = throw UnsupportedOperationException()

    override fun containsValue(value: StoredCredential): Boolean = throw UnsupportedOperationException()

    override fun keySet(): Set<String> = throw UnsupportedOperationException()

    override fun values(): Collection<StoredCredential> = throw UnsupportedOperationException()

    override fun clear(): DataStore<StoredCredential> = throw UnsupportedOperationException()

    /** The stored text of one token. */
    class TokenJson : GenericJson() {
        @field:Key("access_token")
        var accessToken: String? = null

        @field:Key("refresh_token")
        var refreshToken: String? = null

        @field:Key("expires_at")
        var expiresAt: Long? = null
    }

    companion object {
        private val JSON = GsonFactory.getDefaultInstance()

        /** A channel's token is the entry "google-oauth" of the channel's account; the user id is the channel id (DEC Q96). */
        fun forChannels(credentials: CredentialStore) =
            CredentialDataStore(credentials) { CredentialKey(AccountId(it), "google-oauth") }

        /** The library's user id of the one global mail login (DEC Q97). */
        const val MAIL_USER = "mail"

        /** The global mail login's token is the global entry "google-mail", not tied to a channel (DEC Q97). */
        fun forMail(credentials: CredentialStore) =
            CredentialDataStore(credentials) { CredentialKey(null, "google-mail") }
    }
}
