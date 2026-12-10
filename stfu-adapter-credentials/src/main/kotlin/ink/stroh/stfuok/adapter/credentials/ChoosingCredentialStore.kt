package ink.stroh.stfuok.adapter.credentials

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.outbound.CredentialKey
import ink.stroh.stfuok.core.port.outbound.CredentialStore
import ink.stroh.stfuok.core.port.outbound.CredentialStoreException
import ink.stroh.stfuok.core.port.outbound.CredentialStoreKind
import ink.stroh.stfuok.core.port.outbound.CredentialStoreStatus
import ink.stroh.stfuok.core.port.outbound.CredentialStoreStatusSource

/** DEC Q91: the OS store when it can be opened at startup, else the encrypted file. */
class ChoosingCredentialStore(
    openOsStore: () -> CredentialStore,
    private val file: CredentialStore,
    private val log: System.Logger,
) : CredentialStore, CredentialStoreStatusSource {
    /** Null when the OS store could not be opened; then the file is the only store of this run. */
    private val os: CredentialStore?
    private val status: CredentialStoreStatus

    init {
        var opened: CredentialStore? = null
        status = try {
            opened = openOsStore()
            CredentialStoreStatus(CredentialStoreKind.OS_STORE)
        } catch (unavailable: CredentialStoreException) {
            log.log(
                System.Logger.Level.WARNING,
                "The secure storage of the operating system is unavailable ({0}); " +
                    "secrets are kept in the encrypted credential file for this run.",
                unavailable.message,
            )
            CredentialStoreStatus(CredentialStoreKind.FILE_FALLBACK, unavailable.message)
        }
        os = opened
    }

    private val active: CredentialStore get() = os ?: file

    override fun status(): CredentialStoreStatus = status

    override fun save(key: CredentialKey, secret: String) = active.save(key, secret)

    override fun load(key: CredentialKey): String? = TODO()

    override fun delete(key: CredentialKey) = TODO()

    override fun deleteAll(account: AccountId) = TODO()
}
