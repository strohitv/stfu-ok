package ink.stroh.stfuok.core.port.inbound

import ink.stroh.stfuok.core.domain.CredentialStoreStatus

/** Inbound port: which credential store is in use, so the UI can tell the user about a fallback (spec/06 rule 4, DEC Q91). */
interface CredentialStorePort {
    @RequiresPermission(Permission.READ)
    fun credentialStore(caller: CallerContext): UseCaseResult<CredentialStoreInfo>
}

/** [notice] is the message for the user when secrets are not in the OS store, else null. */
data class CredentialStoreInfo(val status: CredentialStoreStatus, val notice: Message?)
