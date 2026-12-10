package ink.stroh.stfuok.adapter.youtube

import com.google.api.client.http.LowLevelHttpRequest
import com.google.api.client.http.LowLevelHttpResponse
import com.google.api.client.testing.http.MockHttpTransport
import com.google.api.client.testing.http.MockLowLevelHttpRequest
import com.google.api.client.testing.http.MockLowLevelHttpResponse
import ink.stroh.stfuok.core.port.outbound.SignedInChannel
import java.io.ByteArrayOutputStream
import java.net.URI
import java.net.URLDecoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.util.Base64
import java.util.Collections

/**
 * Google's token, revocation and YouTube endpoints for adapter tests, on the library's mock transport: no real
 * Google call. Also plays the user's browser. [requests] keeps "<method> <url> <form or empty>" of every call.
 */
class FakeGoogle(var channel: SignedInChannel?, var mailAddress: String) : MockHttpTransport() {
    val requests: MutableList<String> = Collections.synchronizedList(mutableListOf())

    /** The connect and read timeout in milliseconds of every call. */
    val timeouts: MutableList<Pair<Int, Int>> = Collections.synchronizedList(mutableListOf())

    /** When set, the token endpoint answers with this status and body. */
    var tokenFailure: Pair<Int, String>? = null

    /** When set, the YouTube channel list answers with this status and body. */
    var channelsFailure: Pair<Int, String>? = null

    /** When set, the revocation endpoint answers with this status. */
    var revokeStatus = 200

    /** When set, every call fails like a dropped connection. */
    var offline = false

    override fun buildRequest(method: String, url: String): LowLevelHttpRequest = object : MockLowLevelHttpRequest(url) {
        override fun setTimeout(connectTimeout: Int, readTimeout: Int) {
            timeouts += connectTimeout to readTimeout
        }

        override fun execute(): LowLevelHttpResponse {
            val form = ByteArrayOutputStream().also { streamingContent?.writeTo(it) }.toString(Charsets.UTF_8)
            requests += "$method $url $form".trim()
            if (offline) throw java.net.SocketTimeoutException("Read timed out")
            return answer(method, URI(url), parameters(form))
        }
    }

    private fun answer(method: String, url: URI, form: Map<String, String>): LowLevelHttpResponse = when {
        method == "POST" && url.toString() == TOKEN_URL -> tokenFailure?.let { (status, body) -> json(status, body) }
            ?: json(200, tokens(form))
        method == "POST" && url.toString().startsWith(REVOKE_URL) -> json(revokeStatus, "{}")
        method == "GET" && url.path == "/youtube/v3/channels" -> channelsFailure?.let { (status, body) -> json(status, body) }
            ?: json(200, channels())
        else -> json(404, """{"error":"unexpected $method $url"}""")
    }

    private fun tokens(form: Map<String, String>): String {
        val refresh = if (form["grant_type"] == "authorization_code") ",\"refresh_token\":\"refresh-${form["code"]}\"" else ""
        return """{"access_token":"access-${form["code"] ?: "refreshed"}","expires_in":3599,"token_type":"Bearer"$refresh,""" +
            """"id_token":"${idToken()}"}"""
    }

    /** An unsigned ID token: the app reads the address of a token it got straight from Google over TLS. */
    private fun idToken(): String {
        fun part(text: String) = Base64.getUrlEncoder().withoutPadding().encodeToString(text.toByteArray())
        return part("""{"alg":"RS256","typ":"JWT"}""") + "." +
            part("""{"iss":"https://accounts.google.com","sub":"1","aud":"id-1","email":"$mailAddress","email_verified":true}""") + "." + part("signature")
    }

    private fun channels(): String {
        val found = channel ?: return """{"kind":"youtube#channelListResponse","items":[]}"""
        val country = found.region?.let { ""","country":"$it"""" }.orEmpty()
        return """{"kind":"youtube#channelListResponse","items":[{"id":"${found.id}","snippet":{"title":"${found.title}"$country}}]}"""
    }

    private fun json(status: Int, body: String) =
        MockLowLevelHttpResponse().setStatusCode(status).setContentType("application/json; charset=UTF-8").setContent(body)

    /** The user consents in the browser, which follows Google's redirect to the app. */
    fun consentInBrowser(authorizationUrl: String) {
        HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI(redirectAfterConsent(authorizationUrl))).build(), HttpResponse.BodyHandlers.discarding())
    }

    /** The address Google redirects the browser to after consent. */
    fun redirectAfterConsent(authorizationUrl: String, code: String = "code-1"): String {
        val query = parameters(URI(authorizationUrl).rawQuery)
        return "${query.getValue("redirect_uri")}/?state=${query.getValue("state")}&code=$code&scope=x"
    }

    companion object {
        const val TOKEN_URL = "https://oauth2.googleapis.com/token"
        const val REVOKE_URL = "https://oauth2.googleapis.com/revoke"

        fun parameters(query: String?): Map<String, String> = query.orEmpty().split("&").filter { "=" in it }.associate {
            val (name, value) = it.split("=", limit = 2)
            URLDecoder.decode(name, Charsets.UTF_8) to URLDecoder.decode(value, Charsets.UTF_8)
        }
    }
}
