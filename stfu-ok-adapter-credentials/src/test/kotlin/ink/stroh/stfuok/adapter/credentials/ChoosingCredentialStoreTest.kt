package ink.stroh.stfuok.adapter.credentials

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.CredentialStoreKind
import ink.stroh.stfuok.core.domain.CredentialStoreStatus
import ink.stroh.stfuok.core.port.outbound.CredentialKey
import ink.stroh.stfuok.core.port.outbound.CredentialStore
import ink.stroh.stfuok.core.port.outbound.CredentialStoreException
import ink.stroh.stfuok.testkit.InMemoryCredentialStore
import ink.stroh.stfuok.testkit.RecordingLogger
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ChoosingCredentialStoreTest {

    private val os = InMemoryCredentialStore()
    private val file = InMemoryCredentialStore()
    private val log = RecordingLogger()
    private val oauthOfA = CredentialKey(AccountId("a"), "google-oauth")
    private val unavailable: () -> CredentialStore = { throw CredentialStoreException("org.freedesktop.secrets is not on the session bus") }

    @Test
    fun theOsStoreIsUsedWhenItOpens() {
        val store = ChoosingCredentialStore({ os }, file, log)

        store.save(oauthOfA, "token-of-a")

        assertEquals(CredentialStoreStatus(CredentialStoreKind.OS_STORE), store.status())
        assertEquals("token-of-a", os.load(oauthOfA))
        assertNull(file.load(oauthOfA))
        assertEquals(emptyList(), log.entries)
    }

    @Test
    fun theFileIsUsedWhenTheOsStoreDoesNotOpenAndTheReasonIsLoggedAndShown() {
        val store = ChoosingCredentialStore(unavailable, file, log)

        store.save(oauthOfA, "token-of-a")

        val reason = "org.freedesktop.secrets is not on the session bus"
        assertEquals(CredentialStoreStatus(CredentialStoreKind.FILE_FALLBACK, reason), store.status())
        assertEquals("token-of-a", file.load(oauthOfA))
        assertEquals(
            listOf("WARNING The secure storage of the operating system is unavailable ($reason); " +
                "secrets are kept in the encrypted credential file for this run."),
            log.entries,
        )
    }

    @Test
    fun aSecretFoundOnlyInTheFileMovesToTheOsStore() {
        val inOs = CredentialKey(AccountId("a"), "mail")
        os.save(inOs, "mail-in-os")
        file.save(inOs, "older-mail-in-file")
        file.save(oauthOfA, "token-from-the-fallback-run")
        val store = ChoosingCredentialStore({ os }, file, log)

        assertEquals("mail-in-os", store.load(inOs))
        assertEquals("token-from-the-fallback-run", store.load(oauthOfA))

        assertEquals("token-from-the-fallback-run", os.load(oauthOfA))
        assertNull(file.load(oauthOfA))
        assertNull(store.load(CredentialKey(null, "unknown")))
    }

    @Test
    fun deletingRemovesFromBothStores() {
        val mailOfA = CredentialKey(AccountId("a"), "mail")
        val oauthOfB = CredentialKey(AccountId("b"), "google-oauth")
        listOf(os, file).forEach {
            it.save(oauthOfA, "token-of-a")
            it.save(mailOfA, "mail-of-a")
            it.save(oauthOfB, "token-of-b")
        }
        val store = ChoosingCredentialStore({ os }, file, log)

        store.delete(oauthOfB)
        store.deleteAll(AccountId("a"))

        listOf(os, file).forEach { listOf(oauthOfA, mailOfA, oauthOfB).forEach { key -> assertNull(it.load(key)) } }
    }

    /** DEC Q91: a refused unlock prompt is an error of that call, never a silent fallback to the file. */
    @Test
    fun aFailingOsCallFailsAndNeverFallsBackToTheFile() {
        file.save(oauthOfA, "token-in-file")
        val refusing = object : CredentialStore by os {
            override fun load(key: CredentialKey): String? = throw CredentialStoreException("the unlock prompt was dismissed")
            override fun save(key: CredentialKey, secret: String) = throw CredentialStoreException("the unlock prompt was dismissed")
        }
        val store = ChoosingCredentialStore({ refusing }, file, log)

        assertEquals("the unlock prompt was dismissed", assertFailsWith<CredentialStoreException> { store.load(oauthOfA) }.message)
        assertFailsWith<CredentialStoreException> { store.save(CredentialKey(null, "password"), "secret") }

        assertEquals("token-in-file", file.load(oauthOfA))
        assertNull(file.load(CredentialKey(null, "password")))
    }

    @Test
    fun inAFallbackRunOnlyTheFileIsUsedAndTheOsStoreIsOpenedOnce() {
        var openings = 0
        file.save(oauthOfA, "token-in-file")
        val store = ChoosingCredentialStore({ openings++; throw CredentialStoreException("no keyring") }, file, log)

        assertEquals("token-in-file", store.load(oauthOfA))
        store.delete(oauthOfA)

        assertNull(file.load(oauthOfA))
        assertEquals(1, openings)
    }

    /** The D-Bus connection of the Linux store is closed when the app ends. */
    @Test
    fun closingClosesTheOsStore() {
        var closed = false
        val closable = object : CredentialStore by os, AutoCloseable {
            override fun close() {
                closed = true
            }
        }

        ChoosingCredentialStore({ closable }, file, log).close()
        ChoosingCredentialStore(unavailable, file, log).close()

        assertEquals(true, closed)
    }
}
