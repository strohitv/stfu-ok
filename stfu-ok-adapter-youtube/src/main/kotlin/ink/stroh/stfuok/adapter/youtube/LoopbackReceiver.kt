package ink.stroh.stfuok.adapter.youtube

import com.google.api.client.extensions.java6.auth.oauth2.VerificationCodeReceiver
import ink.stroh.stfuok.oauth.Redirect
import java.io.IOException
import java.util.Locale
import java.util.ResourceBundle
import ink.stroh.stfuok.oauth.LoopbackReceiver as SharedLoopbackReceiver

/**
 * The shared loopback receiver (stfu-ok-oauth-loopback, PS7a R1) as the library's receiver interface (DEC Q101), with
 * the page in the app's language (DEC X3, Q243).
 */
class LoopbackReceiver(val expectedState: String, private val locale: Locale = Locale.GERMAN) : VerificationCodeReceiver {
    private val shared = SharedLoopbackReceiver(expectedState, ::page)

    override fun getRedirectUri(): String = shared.redirectUri

    /** Finishes with the address the browser shows after consent, pasted by the user (DEC Q4). */
    fun accept(address: String) = shared.accept(address)

    /** Waits until the sign-in came back. */
    fun await(): Redirect = shared.await()

    override fun waitForCode(): String = when (val redirect = await()) {
        is Redirect.Code -> redirect.code
        else -> throw IOException("The sign-in did not return a code: $redirect")
    }

    override fun stop() = shared.stop()

    private fun page(): String {
        val texts = ResourceBundle.getBundle("i18n/youtube", locale, ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES))
        return "<!DOCTYPE html><html lang=\"${locale.language}\"><head><meta charset=\"utf-8\"><title>${texts.getString("signIn.page.title")}</title>" +
            "</head><body><p>${texts.getString("signIn.page.received")}</p></body></html>"
    }
}
