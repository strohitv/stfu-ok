package ink.stroh.stfuok.playlistservice.adapter.credentials

import ink.stroh.stfuok.ossecrets.SecretStoreException
import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.port.outbound.TokenStore
import ink.stroh.stfuok.playlistservice.testkit.InMemoryTokenStore
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/** PS3 P8, DEC Q291, Q311: the OS store of the running account when it opens at start, else the token file. */
class ChoosingTokenStoreTest {

    private val log = RecordingLogger()
    private val os = InMemoryTokenStore()
    private val file = InMemoryTokenStore()
    private val fileLocation = Path.of("/srv/playlistservice/tokens.properties")
    private val one = ChannelId(1)

    private fun choosing(open: () -> TokenStore) = ChoosingTokenStore(open, file, fileLocation, log)

    private val unavailable: () -> TokenStore = { throw SecretStoreException("The D-Bus session bus is unavailable: no DBUS_SESSION_BUS_ADDRESS") }

    @Test
    fun theOsStoreIsUsedWhenItOpensAndTheChoiceIsLoggedOnce() {
        val store = choosing { os }

        store.save(one, "token")

        assertEquals(listOf("token", null), listOf(os.load(one), file.load(one)))
        assertEquals(listOf("INFO YouTube tokens are kept in the secure storage of the operating system"), log.entries)
    }

    @Test
    fun withoutTheOsStoreTheFileIsUsedAndTheReasonIsLoggedAtInfo() {
        val store = choosing(unavailable)

        store.save(one, "token")

        assertEquals("token", file.load(one))
        assertEquals(
            listOf(
                "INFO YouTube tokens are kept in the token file $fileLocation, readable by its owner only " +
                    "(the secure storage of the operating system is unavailable: The D-Bus session bus is unavailable: no DBUS_SESSION_BUS_ADDRESS)",
            ),
            log.entries,
        )
    }

    /** A system service that becomes a user service again (DEC Q311): its file tokens move into the OS store. */
    @Test
    fun aTokenOnlyTheFileHasMovesIntoTheOsStoreWhenLoaded() {
        file.save(one, "from-file")
        val store = choosing { os }

        assertEquals("from-file", store.load(one))
        assertEquals(listOf("from-file", null), listOf(os.load(one), file.load(one)))
    }

    @Test
    fun deleteRemovesTheTokenFromBothStores() {
        os.save(one, "in-os")
        file.save(one, "in-file")

        choosing { os }.delete(one)

        assertEquals(listOf(null, null), listOf(os.load(one), file.load(one)))
    }

    @Test
    fun openingWritesNothingAndATokenOnlyInAnUnreachableOsStoreIsNotFound() {
        val store = choosing(unavailable)

        assertNull(store.load(one))
        assertNull(file.load(one))
    }

    /** Like DEC Q91: a refused call of the OS store is an error of that call, never a silent switch to the file. */
    @Test
    fun aFailingCallOfTheOpenedOsStoreIsAnError() {
        val refusing = object : TokenStore {
            override fun save(channel: ChannelId, credential: String) = throw SecretStoreException("The Secret Service prompt was dismissed")
            override fun load(channel: ChannelId): String? = throw SecretStoreException("The Secret Service prompt was dismissed")
            override fun delete(channel: ChannelId) = throw SecretStoreException("The Secret Service prompt was dismissed")
        }
        val store = choosing { refusing }

        assertFailsWith<SecretStoreException> { store.save(one, "token") }
        assertNull(file.load(one))
    }
}
