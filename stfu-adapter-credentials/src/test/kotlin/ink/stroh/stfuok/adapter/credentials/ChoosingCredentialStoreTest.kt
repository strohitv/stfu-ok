package ink.stroh.stfuok.adapter.credentials

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.outbound.CredentialKey
import ink.stroh.stfuok.core.port.outbound.CredentialStoreKind
import ink.stroh.stfuok.core.port.outbound.CredentialStoreStatus
import ink.stroh.stfuok.testkit.InMemoryCredentialStore
import ink.stroh.stfuok.testkit.RecordingLogger
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ChoosingCredentialStoreTest {

    private val os = InMemoryCredentialStore()
    private val file = InMemoryCredentialStore()
    private val log = RecordingLogger()
    private val oauthOfA = CredentialKey(AccountId("a"), "google-oauth")

    @Test
    fun theOsStoreIsUsedWhenItOpens() {
        val store = ChoosingCredentialStore({ os }, file, log)

        store.save(oauthOfA, "token-of-a")

        assertEquals(CredentialStoreStatus(CredentialStoreKind.OS_STORE), store.status())
        assertEquals("token-of-a", os.load(oauthOfA))
        assertNull(file.load(oauthOfA))
        assertEquals(emptyList(), log.entries)
    }
}
