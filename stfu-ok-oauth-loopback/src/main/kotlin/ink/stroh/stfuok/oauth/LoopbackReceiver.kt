package ink.stroh.stfuok.oauth

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.net.URISyntaxException
import java.net.URLDecoder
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
 * Receives Google's redirect after consent on 127.0.0.1 and a random port (spec/05, DEC Q4, Q101) on the JDK HTTP
 * server. It checks "state", and it can be finished by a pasted address or stopped. [page] is the HTML the browser
 * shows after the redirect, in the caller's language.
 */
class LoopbackReceiver(val expectedState: String, private val page: () -> String = { DEFAULT_PAGE }) {
    private val result = CompletableFuture<Redirect>()
    private val server: HttpServer by lazy {
        HttpServer.create(InetSocketAddress(InetAddress.getByName(LOOPBACK), 0), 0).apply {
            createContext("/") { answer(it) }
            start()
        }
    }

    /** http://127.0.0.1:<port>; asking for it starts the server. */
    val redirectUri: String get() = "http://$LOOPBACK:${server.address.port}"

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

    /** Ends a wait as [Redirect.Cancelled] and closes the port. */
    fun stop() {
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

    private companion object {
        const val LOOPBACK = "127.0.0.1"
        const val DEFAULT_PAGE = "<!DOCTYPE html><html><head><meta charset=\"utf-8\"></head><body></body></html>"
    }
}
