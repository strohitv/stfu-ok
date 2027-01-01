package ink.stroh.stfuok.adapter.youtube

import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets
import com.google.api.client.json.gson.GsonFactory
import java.io.IOException
import java.nio.file.Path
import kotlin.io.path.bufferedReader

/**
 * The app's OAuth client of type "Desktop app" (spec/05, DEC Q95). A desktop
 * app cannot keep [secret] confidential, but it is still never logged.
 */
data class GoogleClient(val id: String, val secret: String) {
    override fun toString() = "GoogleClient(id=$id)"
}

sealed interface ClientLookup {
    data class Configured(val client: GoogleClient) : ClientLookup

    /** Sign-in is impossible; [reason] is for the log and names what is missing. */
    data class NotConfigured(val reason: String) : ClientLookup
}

/**
 * Finds the app's Google desktop client outside the repository (DEC Q95): the
 * environment variables STFUOK_GOOGLE_CLIENT_ID and STFUOK_GOOGLE_CLIENT_SECRET,
 * or the client JSON downloaded from the Google Cloud console.
 */
class GoogleClientSource(private val environment: Map<String, String>, private val clientFile: Path?) {

    fun lookup(): ClientLookup {
        val environmentId = environment[CLIENT_ID]
        if (environmentId != null) {
            val environmentSecret = environment[CLIENT_SECRET]
            if (environmentSecret.isNullOrBlank()) return ClientLookup.NotConfigured("$CLIENT_ID is set, but $CLIENT_SECRET is not")
            return ClientLookup.Configured(GoogleClient(environmentId, environmentSecret))
        }
        if (clientFile == null) {
            return ClientLookup.NotConfigured("neither $CLIENT_ID and $CLIENT_SECRET nor $CLIENT_FILE_PROPERTY is set")
        }
        val installed = try {
            clientFile.bufferedReader().use { GoogleClientSecrets.load(GsonFactory.getDefaultInstance(), it) }.installed
        } catch (_: IOException) {
            return ClientLookup.NotConfigured("the client file $clientFile cannot be read")
        } catch (_: RuntimeException) {
            // The JSON parser fails with unchecked exceptions (even NullPointerException) on damaged text.
            return noDesktopClient()
        }
        val id = installed?.clientId
        val secret = installed?.clientSecret
        if (id.isNullOrBlank() || secret.isNullOrBlank()) return noDesktopClient()
        return ClientLookup.Configured(GoogleClient(id, secret))
    }

    private fun noDesktopClient() = ClientLookup.NotConfigured("the client file $clientFile holds no desktop client")

    companion object {
        const val CLIENT_ID = "STFUOK_GOOGLE_CLIENT_ID"
        const val CLIENT_SECRET = "STFUOK_GOOGLE_CLIENT_SECRET"
        const val CLIENT_FILE_PROPERTY = "stfuok.google.client-file"
    }
}
