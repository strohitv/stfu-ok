package ink.stroh.stfuok.adapter.credentials

import ink.stroh.stfuok.core.port.outbound.CredentialStoreException
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class OsCredentialStoresTest {

    @Test
    fun anOperatingSystemWithoutASupportedStoreGivesTheReason() {
        val failure = assertFailsWith<CredentialStoreException> { OsCredentialStores.open("FreeBSD", "stfu-ok-test") }

        assertEquals("No secure storage of the operating system is supported on FreeBSD", failure.message)
    }
}
