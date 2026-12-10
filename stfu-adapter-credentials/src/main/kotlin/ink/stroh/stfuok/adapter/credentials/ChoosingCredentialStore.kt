package ink.stroh.stfuok.adapter.credentials

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.outbound.CredentialKey
import ink.stroh.stfuok.core.port.outbound.CredentialStore
import ink.stroh.stfuok.core.port.outbound.CredentialStoreKind
import ink.stroh.stfuok.core.port.outbound.CredentialStoreStatus
import ink.stroh.stfuok.core.port.outbound.CredentialStoreStatusSource

/** DEC Q91: the OS store when it can be opened at startup, else the encrypted file. */
class ChoosingCredentialStore(
    openOsStore: () -> CredentialStore,
    private val file: CredentialStore,
    private val log: System.Logger,
) : CredentialStore, CredentialStoreStatusSource {
    private val os: CredentialStore = openOsStore()

    override fun status(): CredentialStoreStatus = CredentialStoreStatus(CredentialStoreKind.OS_STORE)

    override fun save(key: CredentialKey, secret: String) = os.save(key, secret)

    override fun load(key: CredentialKey): String? = TODO()

    override fun delete(key: CredentialKey) = TODO()

    override fun deleteAll(account: AccountId) = TODO()
}
