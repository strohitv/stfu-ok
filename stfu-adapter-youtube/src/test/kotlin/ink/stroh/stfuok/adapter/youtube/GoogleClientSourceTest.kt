package ink.stroh.stfuok.adapter.youtube

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** Where the app's Google desktop client comes from (spec/05, DEC Q95). */
class GoogleClientSourceTest {

    @TempDir
    lateinit var folder: Path

    /** The JSON the Google Cloud console offers for download for a client of type "Desktop app". */
    private fun clientFile(id: String, secret: String): Path = folder.resolve("client_secret.json").also {
        it.writeText(
            """{"installed":{"client_id":"$id","project_id":"stfu-test","auth_uri":"https://accounts.google.com/o/oauth2/auth",""" +
                """"token_uri":"https://oauth2.googleapis.com/token","client_secret":"$secret","redirect_uris":["http://localhost"]}}""",
        )
    }

    @Test
    fun theEnvironmentVariablesGiveTheClient() {
        val environment = mapOf("STFU_GOOGLE_CLIENT_ID" to "id-1.apps.googleusercontent.com", "STFU_GOOGLE_CLIENT_SECRET" to "secret-1")

        val lookup = GoogleClientSource(environment, clientFile = null).lookup()

        assertEquals(ClientLookup.Configured(GoogleClient("id-1.apps.googleusercontent.com", "secret-1")), lookup)
    }

    @Test
    fun theClientFileGivesTheClient() {
        val file = clientFile("id-2.apps.googleusercontent.com", "secret-2")

        val lookup = GoogleClientSource(emptyMap(), file).lookup()

        assertEquals(ClientLookup.Configured(GoogleClient("id-2.apps.googleusercontent.com", "secret-2")), lookup)
    }

    @Test
    fun theEnvironmentVariablesWinOverTheClientFile() {
        val environment = mapOf("STFU_GOOGLE_CLIENT_ID" to "id-env", "STFU_GOOGLE_CLIENT_SECRET" to "secret-env")

        val lookup = GoogleClientSource(environment, clientFile("id-file", "secret-file")).lookup()

        assertEquals(ClientLookup.Configured(GoogleClient("id-env", "secret-env")), lookup)
    }

    @Test
    fun withoutVariablesAndFileTheClientIsNotConfigured() {
        val lookup = GoogleClientSource(emptyMap(), clientFile = null).lookup()

        assertEquals(
            ClientLookup.NotConfigured("neither STFU_GOOGLE_CLIENT_ID and STFU_GOOGLE_CLIENT_SECRET nor stfu.google.client-file is set"),
            lookup,
        )
    }

    @Test
    fun aMissingClientFileIsNotConfigured() {
        val file = folder.resolve("missing.json")

        val lookup = GoogleClientSource(emptyMap(), file).lookup()

        assertEquals(ClientLookup.NotConfigured("the client file $file cannot be read"), lookup)
    }

    @Test
    fun aDamagedClientFileIsNotConfigured() {
        val file = folder.resolve("damaged.json").also { it.writeText("{\"installed\": {\"client_id\": ") }

        val lookup = GoogleClientSource(emptyMap(), file).lookup()

        assertEquals(ClientLookup.NotConfigured("the client file $file holds no desktop client"), lookup)
    }

    @Test
    fun theClientFileOfAWebClientIsNotConfigured() {
        val file = folder.resolve("web.json").also { it.writeText("{\"web\":{\"client_id\":\"id-web\",\"client_secret\":\"secret-web\"}}") }

        val lookup = GoogleClientSource(emptyMap(), file).lookup()

        assertEquals(ClientLookup.NotConfigured("the client file $file holds no desktop client"), lookup)
    }

    @Test
    fun anIdWithoutSecretIsNotConfigured() {
        val lookup = GoogleClientSource(mapOf("STFU_GOOGLE_CLIENT_ID" to "id-1", "STFU_GOOGLE_CLIENT_SECRET" to " "), null).lookup()

        assertEquals(ClientLookup.NotConfigured("STFU_GOOGLE_CLIENT_ID is set, but STFU_GOOGLE_CLIENT_SECRET is not"), lookup)
    }

    @Test
    fun theClientsTextNeverShowsTheSecret() {
        val text = GoogleClient("id-1", "secret-text").toString()

        assertFalse("secret-text" in text, text)
    }
}
