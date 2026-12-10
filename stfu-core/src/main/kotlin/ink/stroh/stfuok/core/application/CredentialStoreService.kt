package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CredentialStoreInfo
import ink.stroh.stfuok.core.port.inbound.CredentialStorePort
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.CredentialStoreStatusSource

/** Tells which credential store is in use (DEC Q91). */
class CredentialStoreService(private val source: CredentialStoreStatusSource) : CredentialStorePort {
    override fun credentialStore(caller: CallerContext): UseCaseResult<CredentialStoreInfo> =
        UseCaseResult.Success(CredentialStoreInfo(source.status(), null))
}
