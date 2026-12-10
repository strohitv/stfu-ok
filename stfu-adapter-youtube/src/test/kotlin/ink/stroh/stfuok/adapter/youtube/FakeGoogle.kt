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
import java.util.Queue
import java.util.concurrent.ConcurrentLinkedQueue

/**
 * Google's token, revocation and YouTube endpoints for adapter tests, on the library's mock transport: no real
 * Google call. Also plays the user's browser. [requests] keeps "<method> <url> <form or empty>" of every call; for
 * a video upload "<method> <url> <content range>".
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

    /** A resumable video upload as YouTube saw it: its start and the bytes received so far. */
    class Upload(val query: Map<String, String>, val headers: Map<String, String>, val metadata: String) {
        val received = ByteArrayOutputStream()
    }

    val uploads: MutableList<Upload> = Collections.synchronizedList(mutableListOf())

    /** The id of the video an upload creates. */
    var videoId = "vid-1"

    /** Answers (status, body) that replace the next answers to upload calls, in order; status 0 drops the connection. */
    val uploadAnswers: Queue<Pair<Int, String>> = ConcurrentLinkedQueue()

    /** Called with the bytes received so far after each chunk. */
    @Volatile
    var onChunk: (Long) -> Unit = {}

    override fun buildRequest(method: String, url: String): LowLevelHttpRequest = object : MockLowLevelHttpRequest(url) {
        override fun setTimeout(connectTimeout: Int, readTimeout: Int) {
            timeouts += connectTimeout to readTimeout
        }

        override fun execute(): LowLevelHttpResponse {
            if (URI(url).path.startsWith(UPLOAD_PATH)) return upload(method, URI(url), this)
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

    private fun upload(method: String, url: URI, request: MockLowLevelHttpRequest): LowLevelHttpResponse {
        val range = request.getFirstHeaderValue("content-range").orEmpty()
        requests += "$method $url $range".trim()
        uploadAnswers.poll()?.let { (status, body) ->
            if (status == 0) throw java.net.SocketTimeoutException("Read timed out")
            return json(status, body)
        }
        if (method == "POST") {
            uploads += Upload(parameters(url.rawQuery), request.headers.mapValues { it.value.first() }, request.contentAsString)
            return MockLowLevelHttpResponse().setStatusCode(200).addHeader("Location", "https://youtube.googleapis.com$UPLOAD_PATH?uploadType=resumable&upload_id=session-${uploads.size}")
        }
        val upload = uploads.last()
        val total = range.substringAfter('/').toLong()
        if (!range.startsWith("bytes */")) {
            val start = range.removePrefix("bytes ").substringBefore('-').toLong()
            val bytes = ByteArrayOutputStream().also { request.streamingContent.writeTo(it) }.toByteArray()
            val known = upload.received.size() - start
            upload.received.write(bytes, known.toInt(), bytes.size - known.toInt())
            onChunk(upload.received.size().toLong())
        }
        val got = upload.received.size()
        if (got.toLong() == total) return json(200, """{"kind":"youtube#video","id":"$videoId"}""")
        return MockLowLevelHttpResponse().setStatusCode(308).apply { if (got > 0) addHeader("Range", "bytes=0-${got - 1}") }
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
        const val UPLOAD_PATH = "/upload/youtube/v3/videos"

        /** The parameters of a query or form; a repeated one (part=a&part=b) gives its values joined by commas. */
        fun parameters(query: String?): Map<String, String> = query.orEmpty().split("&").filter { "=" in it }
            .map { it.split("=", limit = 2).map { part -> URLDecoder.decode(part, Charsets.UTF_8) } }
            .groupBy({ it[0] }, { it[1] })
            .mapValues { (_, values) -> values.joinToString(",") }
    }
}
