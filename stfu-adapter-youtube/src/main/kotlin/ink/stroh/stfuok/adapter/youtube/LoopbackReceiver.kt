package ink.stroh.stfuok.adapter.youtube

import com.google.api.client.extensions.java6.auth.oauth2.VerificationCodeReceiver
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.net.URISyntaxException
import java.net.URLDecoder
import java.util.ResourceBundle
import java.util.concurrent.CompletableFuture

/** How a sign-in came back from Google's consent page. */
sealed interface Redirect {
    data class Code(val code: String) : Redirect {
        override fun toString() = "Code"
    }

    /** The "state" is not the one of this sign-in: the redirect was not started by this app. */
    data object WrongState : Redirect

    /** The user refused the consent. */
    data object Denied : Redirect

    /** Google reported another error, or the redirect holds no code; [reason] is for the log. */
    data class Error(val reason: String) : Redirect

    /** The receiver was stopped before the sign-in came back. */
    data object Cancelled : Redirect
}

/**
 * Receives Google's redirect after consent on 127.0.0.1 and a random port (spec/05, DEC Q4, Q101): the library's
 * receiver interface on the JDK HTTP server. Unlike the library's LocalServerReceiver it checks "state", and it
 * can be finished by a pasted address or stopped.
 */
class LoopbackReceiver(val expectedState: String, private val locale: java.util.Locale = java.util.Locale.GERMAN) : VerificationCodeReceiver {
    private val result = CompletableFuture<Redirect>()
    private val server: HttpServer by lazy {
        HttpServer.create(InetSocketAddress(InetAddress.getByName(LOOPBACK), 0), 0).apply {
            createContext("/") { answer(it) }
            start()
        }
    }

    override fun getRedirectUri(): String = "http://$LOOPBACK:${server.address.port}"

    /** Finishes with the address the browser shows after consent, pasted by the user (DEC Q4). */
    fun accept(address: String) {
        val uri = try {
            URI(address.trim())
        } catch (_: URISyntaxException) {
            null
        }
        result.complete(if (uri == null) Redirect.Error("the pasted text is not an address") else parse(uri))
    }

    /** Waits until the sign-in came back. */
    fun await(): Redirect = result.get()

    override fun waitForCode(): String = when (val redirect = await()) {
        is Redirect.Code -> redirect.code
        else -> throw IOException("The sign-in did not return a code: $redirect")
    }

    override fun stop() {
        result.complete(Redirect.Cancelled)
        server.stop(0)
    }

    private fun answer(exchange: HttpExchange) {
        val redirect = parse(exchange.requestURI)
        val page = page().toByteArray()
        exchange.responseHeaders.add("Content-Type", "text/html; charset=utf-8")
        exchange.sendResponseHeaders(200, page.size.toLong())
        exchange.responseBody.use { it.write(page) }
        result.complete(redirect)
    }

    private fun parse(address: URI): Redirect {
        val parameters = address.rawQuery.orEmpty().split("&").filter { "=" in it }.associate {
            val (name, value) = it.split("=", limit = 2)
            name to URLDecoder.decode(value, Charsets.UTF_8)
        }
        if (parameters["state"] != expectedState) return Redirect.WrongState
        val error = parameters["error"]
        if (error == "access_denied") return Redirect.Denied
        if (error != null) return Redirect.Error(error)
        val code = parameters["code"] ?: return Redirect.Error("no code in the redirect")
        return Redirect.Code(code)
    }

    private fun page(): String {
        val texts = ResourceBundle.getBundle("i18n/youtube", locale, ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES))
        return "<!DOCTYPE html><html lang=\"${locale.language}\"><head><meta charset=\"utf-8\"><title>${texts.getString("signIn.page.title")}</title>" +
            "</head><body><p>${texts.getString("signIn.page.received")}</p></body></html>"
    }

    private companion object {
        const val LOOPBACK = "127.0.0.1"
    }
}
