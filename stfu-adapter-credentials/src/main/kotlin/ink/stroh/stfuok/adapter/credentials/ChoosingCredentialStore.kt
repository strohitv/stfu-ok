package ink.stroh.stfuok.adapter.credentials

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.CredentialStoreKind
import ink.stroh.stfuok.core.domain.CredentialStoreStatus
import ink.stroh.stfuok.core.port.outbound.CredentialKey
import ink.stroh.stfuok.core.port.outbound.CredentialStore
import ink.stroh.stfuok.core.port.outbound.CredentialStoreException
import ink.stroh.stfuok.core.port.outbound.CredentialStoreStatusSource

/** DEC Q91: the OS store when it can be opened at startup, else the encrypted file. */
class ChoosingCredentialStore(
    openOsStore: () -> CredentialStore,
    private val file: CredentialStore,
    private val log: System.Logger,
) : CredentialStore, CredentialStoreStatusSource, AutoCloseable {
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

    @Synchronized
    override fun save(key: CredentialKey, secret: String) = active.save(key, secret)

    /** The OS store first; a secret only the file has (from a fallback run) moves to the OS store. */
    @Synchronized
    override fun load(key: CredentialKey): String? {
        val os = os ?: return file.load(key)
        return os.load(key) ?: file.load(key)?.also {
            os.save(key, it)
            file.delete(key)
        }
    }

    /** From both stores, so no copy is left behind (DEC Q91). */
    @Synchronized
    override fun delete(key: CredentialKey) {
        os?.delete(key)
        file.delete(key)
    }

    @Synchronized
    override fun deleteAll(account: AccountId) {
        os?.deleteAll(account)
        file.deleteAll(account)
    }

    /** Closes the OS store's connection, if it has one; Spring calls it when the app ends. */
    override fun close() {
        (os as? AutoCloseable)?.close()
    }
}
