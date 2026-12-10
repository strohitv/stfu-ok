package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.AccountId

/**
 * Names a secret: an account's (spec/06 rule 3) or, with [account] null, a global one such as the PostgreSQL
 * password (DEC Q89); [name] tells the secrets of one owner apart, for example "google-oauth".
 */
data class CredentialKey(val account: AccountId?, val name: String)

/**
 * Outbound port: keeps secrets out of the database and the config files (spec/06 rule 4, DEC Q89). Secrets are
 * opaque text. A call that cannot be carried out (for example a refused unlock prompt, DEC Q91) throws
 * [CredentialStoreException]; it never falls back silently.
 */
interface CredentialStore {
    /** Stores [secret] under [key], replacing a stored one. */
    fun save(key: CredentialKey, secret: String)

    /** The secret stored under [key], or null. */
    fun load(key: CredentialKey): String?

    /** Removes the secret under [key]; nothing happens when there is none. */
    fun delete(key: CredentialKey)

    /** Removes every secret of [account]; global secrets and other accounts stay. */
    fun deleteAll(account: AccountId)
}

/** A credential store call failed; [message] names the reason and never holds a secret. */
class CredentialStoreException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)

/** Where secrets are kept in this run (DEC Q91). */
enum class CredentialStoreKind {
    /** The operating system's secure storage. */
    OS_STORE,

    /** The encrypted file, because the OS store is unavailable. */
    FILE_FALLBACK,
}

/** Which store is in use; [reason] says why the OS store is unavailable (never a secret). */
data class CredentialStoreStatus(val kind: CredentialStoreKind, val reason: String? = null)

/** Outbound port: the credential store in use, chosen once at startup (DEC Q91). */
fun interface CredentialStoreStatusSource {
    fun status(): CredentialStoreStatus
}
