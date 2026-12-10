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

    /** Runs on Linux and in CI on every OS: there the store of another OS cannot be loaded, and the reason names it. */
    @Test
    fun windowsAndMacOsUseTheirOwnStoreThroughJavaKeyring() {
        val ownOs = System.getProperty("os.name")
        val others = mapOf("Windows 11" to "Windows Credential Manager", "Mac OS X" to "macOS Keychain").filterKeys { !ownOs.startsWith(it.take(3)) }

        others.forEach { (os, store) ->
            val failure = assertFailsWith<CredentialStoreException> { OsCredentialStores.open(os, "stfu-ok-test") }
            assertEquals("The $store is unavailable", failure.message!!.substringBefore(":"))
        }
    }
}
