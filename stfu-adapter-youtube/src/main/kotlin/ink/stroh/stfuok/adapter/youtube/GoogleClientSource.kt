package ink.stroh.stfuok.adapter.youtube

import java.nio.file.Path

/** The app's OAuth client of type "Desktop app" (spec/05, DEC Q95). */
data class GoogleClient(val id: String, val secret: String)

sealed interface ClientLookup {
    data class Configured(val client: GoogleClient) : ClientLookup
}

/**
 * Finds the app's Google desktop client outside the repository (DEC Q95): the
 * environment variables STFU_GOOGLE_CLIENT_ID and STFU_GOOGLE_CLIENT_SECRET,
 * or the client JSON downloaded from the Google Cloud console.
 */
class GoogleClientSource(private val environment: Map<String, String>, private val clientFile: Path?) {

    fun lookup(): ClientLookup =
        ClientLookup.Configured(GoogleClient(environment.getValue(CLIENT_ID), environment.getValue(CLIENT_SECRET)))

    companion object {
        const val CLIENT_ID = "STFU_GOOGLE_CLIENT_ID"
        const val CLIENT_SECRET = "STFU_GOOGLE_CLIENT_SECRET"
    }
}
