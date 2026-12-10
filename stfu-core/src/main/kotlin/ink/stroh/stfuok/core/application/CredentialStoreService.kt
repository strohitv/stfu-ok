package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.CredentialStoreKind
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CredentialStoreInfo
import ink.stroh.stfuok.core.port.inbound.CredentialStorePort
import ink.stroh.stfuok.core.port.inbound.Message
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.CredentialStoreStatusSource

/** Tells which credential store is in use (DEC Q91). */
class CredentialStoreService(private val source: CredentialStoreStatusSource) : CredentialStorePort {
    override fun credentialStore(caller: CallerContext): UseCaseResult<CredentialStoreInfo> {
        val status = source.status()
        val notice = when (status.kind) {
            CredentialStoreKind.OS_STORE -> null
            CredentialStoreKind.FILE_FALLBACK -> Message(FILE_FALLBACK_NOTICE, listOfNotNull(status.reason))
        }
        return UseCaseResult.Success(CredentialStoreInfo(status, notice))
    }

    companion object {
        /** Its German text is in the credential adapter's bundle (i18n/credentials). */
        const val FILE_FALLBACK_NOTICE = "credentials.fileFallback"
    }
}
