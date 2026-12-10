package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.CredentialStoreService
import ink.stroh.stfuok.core.domain.CredentialStoreKind
import ink.stroh.stfuok.core.domain.CredentialStoreStatus
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CredentialStoreInfo
import ink.stroh.stfuok.core.port.inbound.Message
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import kotlin.test.Test
import kotlin.test.assertEquals

/** spec/06 rule 4 "tell the user", DEC Q91: the status of the credential store for the UI. */
class CredentialStoreServiceTest {

    private val caller = CallerContext.LOCAL_DESKTOP

    @Test
    fun theOsStoreNeedsNoNotice() {
        val status = CredentialStoreStatus(CredentialStoreKind.OS_STORE)

        val result = CredentialStoreService { status }.credentialStore(caller)

        assertEquals(UseCaseResult.Success(CredentialStoreInfo(status, null)), result)
    }

    @Test
    fun theFileFallbackComesWithANoticeNamingTheReason() {
        val status = CredentialStoreStatus(CredentialStoreKind.FILE_FALLBACK, "no keyring")

        val result = CredentialStoreService { status }.credentialStore(caller)

        val notice = Message(CredentialStoreService.FILE_FALLBACK_NOTICE, listOf("no keyring"))
        assertEquals(UseCaseResult.Success(CredentialStoreInfo(status, notice)), result)
        assertEquals("credentials.fileFallback", CredentialStoreService.FILE_FALLBACK_NOTICE)
    }
}
