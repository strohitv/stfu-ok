package ink.stroh.stfuok.playlistservice.adapter.youtube

import java.nio.file.Path
import kotlin.io.path.writeText
import org.junit.jupiter.api.io.TempDir
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** PS4 test 2: the service's copy of the app's OAuth client (P2). */
class ServiceClientSourceTest {
    @TempDir
    lateinit var folder: Path

    private fun clientFile(text: String): Path = folder.resolve("client.json").also { it.writeText(text) }

    private fun reasonOf(lookup: ClientLookup): String = assertIs<ClientLookup.NotConfigured>(lookup).reason

    @Test
    fun `the environment variables give the client`() {
        val lookup = ServiceClientSource(mapOf(ID to "id-1", SECRET to "secret-1"), null).lookup()

        assertEquals(ServiceGoogleClient("id-1", "secret-1"), assertIs<ClientLookup.Configured>(lookup).client)
    }

    @Test
    fun `an id without a secret is not configured`() {
        val reason = reasonOf(ServiceClientSource(mapOf(ID to "id-1", SECRET to " "), null).lookup())

        assertTrue(SECRET in reason, reason)
    }

    @Test
    fun `the installed client of the client file is used`() {
        val file = clientFile("""{"installed":{"client_id":"file-id","client_secret":"file-secret","redirect_uris":["http://localhost"]}}""")

        val lookup = ServiceClientSource(emptyMap(), file).lookup()

        assertEquals(ServiceGoogleClient("file-id", "file-secret"), assertIs<ClientLookup.Configured>(lookup).client)
    }

    @Test
    fun `without variables and file the reason names both variables and the property`() {
        val reason = reasonOf(ServiceClientSource(emptyMap(), null).lookup())

        assertTrue(ID in reason && SECRET in reason && ServiceClientSource.CLIENT_FILE_PROPERTY in reason, reason)
    }

    @Test
    fun `a missing file is not configured and named`() {
        val missing = folder.resolve("missing.json")

        val reason = reasonOf(ServiceClientSource(emptyMap(), missing).lookup())

        assertTrue(missing.toString() in reason, reason)
    }

    @Test
    fun `a file without an installed client is not configured`() {
        val file = clientFile("""{"web":{"client_id":"web-id","client_secret":"web-secret"}}""")

        val reason = reasonOf(ServiceClientSource(emptyMap(), file).lookup())

        assertTrue("no desktop client" in reason, reason)
        assertFalse("web-secret" in reason, reason)
    }

    @Test
    fun `damaged json is not configured`() {
        val file = clientFile("""{"installed":{"client_id":""")

        val reason = reasonOf(ServiceClientSource(emptyMap(), file).lookup())

        assertTrue("no desktop client" in reason, reason)
    }

    @Test
    fun `the secret never appears in toString`() {
        assertFalse("secret-1" in ServiceGoogleClient("id-1", "secret-1").toString())
    }

    @Test
    fun `the environment variables win over the client file`() {
        val file = clientFile("""{"installed":{"client_id":"file-id","client_secret":"file-secret"}}""")

        val lookup = ServiceClientSource(mapOf(ID to "id-1", SECRET to "secret-1"), file).lookup()

        assertEquals("id-1", assertIs<ClientLookup.Configured>(lookup).client.id)
    }

    @Test
    fun `blank variables count as not set, so the client file is used`() {
        val file = clientFile("""{"installed":{"client_id":"file-id","client_secret":"file-secret"}}""")

        val lookup = ServiceClientSource(mapOf(ID to "", SECRET to ""), file).lookup()

        assertEquals("file-id", assertIs<ClientLookup.Configured>(lookup).client.id)
    }

    private companion object {
        const val ID = "STFUOK_GOOGLE_CLIENT_ID"
        const val SECRET = "STFUOK_GOOGLE_CLIENT_SECRET"
    }
}
