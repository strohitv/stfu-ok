package ink.stroh.stfuok.adapter.youtube

import kotlin.test.Test
import kotlin.test.assertEquals

/** Where the app's Google desktop client comes from (spec/05, DEC Q95). */
class GoogleClientSourceTest {

    @Test
    fun theEnvironmentVariablesGiveTheClient() {
        val environment = mapOf("STFU_GOOGLE_CLIENT_ID" to "id-1.apps.googleusercontent.com", "STFU_GOOGLE_CLIENT_SECRET" to "secret-1")

        val lookup = GoogleClientSource(environment, clientFile = null).lookup()

        assertEquals(ClientLookup.Configured(GoogleClient("id-1.apps.googleusercontent.com", "secret-1")), lookup)
    }
}
