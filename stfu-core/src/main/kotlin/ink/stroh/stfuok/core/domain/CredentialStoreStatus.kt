package ink.stroh.stfuok.core.domain

/** Where secrets are kept in this run (DEC Q91). */
enum class CredentialStoreKind {
    /** The operating system's secure storage. */
    OS_STORE,

    /** The encrypted file, because the OS store is unavailable. */
    FILE_FALLBACK,
}

/** Which store is in use; [reason] says why the OS store is unavailable (never a secret). */
data class CredentialStoreStatus(val kind: CredentialStoreKind, val reason: String? = null)
