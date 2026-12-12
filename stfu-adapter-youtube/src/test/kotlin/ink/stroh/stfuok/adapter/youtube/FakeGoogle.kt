package ink.stroh.stfuok.adapter.youtube

import com.google.api.client.http.LowLevelHttpRequest
import com.google.api.client.json.gson.GsonFactory
import com.google.api.client.http.LowLevelHttpResponse
import com.google.api.client.testing.http.MockHttpTransport
import com.google.api.client.testing.http.MockLowLevelHttpRequest
import com.google.api.client.testing.http.MockLowLevelHttpResponse
import com.google.api.services.youtube.model.Video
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
import java.util.concurrent.ConcurrentHashMap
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

        /** YouTube keeps only the first [bytes] it received, as it may with a chunk. */
        fun keepOnly(bytes: Int) {
            val kept = received.toByteArray().copyOf(bytes)
            received.reset()
            received.write(kept)
        }
    }

    val uploads: MutableList<Upload> = Collections.synchronizedList(mutableListOf())

    /** The id of the video an upload creates. */
    var videoId = "vid-1"

    /**
     * Answers (status, body) that replace the next answers to upload calls, in order; status 0 drops the connection,
     * and for status 308 the body is the Range header (empty: none).
     */
    val uploadAnswers: Queue<Pair<Int, String>> = ConcurrentLinkedQueue()

    /** The videos on the channel as YouTube's JSON, by id: videos.list reads them, videos.update replaces them. */
    val videos: MutableMap<String, String> = Collections.synchronizedMap(mutableMapOf())

    /** Answers (status, body) that replace the next answers to video list and update calls, in order; status 0 drops the connection. */
    val videoAnswers: Queue<Pair<Int, String>> = ConcurrentLinkedQueue()

    /** A thumbnail as YouTube got it. */
    class Thumbnail(val query: Map<String, String>, val contentType: String?, val bytes: ByteArray)

    val thumbnails: MutableList<Thumbnail> = Collections.synchronizedList(mutableListOf())

    /** Answers (status, body) that replace the next answers to thumbnail calls, in order; status 0 drops the connection. */
    val thumbnailAnswers: Queue<Pair<Int, String>> = ConcurrentLinkedQueue()

    /** The channel's own playlists as YouTube's JSON, in YouTube's order; playlists.list with mine=true gives them. */
    val channelPlaylists: MutableList<String> = Collections.synchronizedList(mutableListOf())

    /** At most this many playlists per page; YouTube may give fewer than asked for. */
    var playlistPageSize = 50

    /** The bodies of the playlist items inserted so far, in order. */
    val playlistItems: MutableList<String> = Collections.synchronizedList(mutableListOf())

    /** Answers (status, body) that replace the next answers to playlist calls, in order; status 0 drops the connection. */
    val playlistAnswers: Queue<Pair<Int, String>> = ConcurrentLinkedQueue()

    /** The video categories as YouTube's JSON per "<regionCode> <hl>", in YouTube's order; videoCategories.list gives them. */
    val categories: MutableMap<String, List<String>> = ConcurrentHashMap()

    /** The languages as YouTube's JSON per hl, in YouTube's order; i18nLanguages.list gives them. */
    val languages: MutableMap<String, List<String>> = ConcurrentHashMap()

    /** Answers (status, body) that replace the next answers to category and language calls; status 0 drops the connection. */
    val catalogAnswers: Queue<Pair<Int, String>> = ConcurrentLinkedQueue()

    /** The MIME messages Gmail took (decoded from "raw"), in order, each with the Authorization header it came with. */
    val sentMails: MutableList<Pair<String, String?>> = Collections.synchronizedList(mutableListOf())

    /** Answers (status, body) that replace the next answers to Gmail calls, in order; status 0 drops the connection. */
    val mailAnswers: Queue<Pair<Int, String>> = ConcurrentLinkedQueue()

    /** When set, the next 308 of an upload carries this Retry-After header. */
    @Volatile
    var nextRetryAfter: String? = null

    /** Called with the bytes received so far after each chunk. */
    @Volatile
    var onChunk: (Long) -> Unit = {}

    override fun buildRequest(method: String, url: String): LowLevelHttpRequest = object : MockLowLevelHttpRequest(url) {
        override fun setTimeout(connectTimeout: Int, readTimeout: Int) {
            timeouts += connectTimeout to readTimeout
        }

        override fun execute(): LowLevelHttpResponse {
            if (URI(url).path.startsWith(UPLOAD_PATH)) return upload(method, URI(url), this)
            if (URI(url).path == THUMBNAIL_PATH) return thumbnail(method, URI(url), this)
            val form = contentAsString
            requests += "$method $url $form".trim()
            if (offline) throw java.net.SocketTimeoutException("Read timed out")
            if (URI(url).path == GMAIL_SEND_PATH) return gmail(method, form, getFirstHeaderValue("Authorization"))
            return answer(method, URI(url), parameters(form), form)
        }
    }

    private fun answer(method: String, url: URI, form: Map<String, String>, body: String): LowLevelHttpResponse = when {
        method == "POST" && url.toString() == TOKEN_URL -> tokenFailure?.let { (status, body) -> json(status, body) }
            ?: json(200, tokens(form))
        method == "POST" && url.toString().startsWith(REVOKE_URL) -> json(revokeStatus, "{}")
        url.path == "/youtube/v3/videos" -> videoAnswers.poll()?.let { (status, body) ->
            if (status == 0) throw java.net.SocketTimeoutException("Read timed out")
            json(status, body)
        } ?: video(method, url, body)
        url.path.startsWith("/youtube/v3/playlist") -> playlistAnswers.poll()?.let { (status, body) ->
            if (status == 0) throw java.net.SocketTimeoutException("Read timed out")
            json(status, body)
        } ?: playlists(method, url, body)
        url.path in CATALOG_PATHS -> catalogAnswers.poll()?.let { (status, body) ->
            if (status == 0) throw java.net.SocketTimeoutException("Read timed out")
            json(status, body)
        } ?: catalog(method, url)
        method == "GET" && url.path == "/youtube/v3/channels" -> channelsFailure?.let { (status, body) -> json(status, body) }
            ?: json(200, channels())
        else -> json(404, """{"error":"unexpected $method $url"}""")
    }

    private fun upload(method: String, url: URI, request: MockLowLevelHttpRequest): LowLevelHttpResponse {
        val range = request.getFirstHeaderValue("content-range").orEmpty()
        requests += "$method $url $range".trim()
        uploadAnswers.poll()?.let { (status, body) ->
            if (status == 0) throw java.net.SocketTimeoutException("Read timed out")
            if (status == 308) return MockLowLevelHttpResponse().setStatusCode(308).apply { if (body.isNotEmpty()) addHeader("Range", body) }
            return json(status, body)
        }
        if (method == "POST") {
            uploads += Upload(parameters(url.rawQuery), request.headers.mapValues { it.value.first() }, request.contentAsString)
            return MockLowLevelHttpResponse().setStatusCode(200).addHeader("Location", "https://youtube.googleapis.com$UPLOAD_PATH?uploadType=resumable&upload_id=session-${uploads.size}")
        }
        val upload = sessionOf(url) ?: return json(404, """{"error":{"code":404,"message":"Not Found","errors":[{"reason":"notFound","message":"Not Found"}]}}""")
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
        return MockLowLevelHttpResponse().setStatusCode(308).apply {
            if (got > 0) addHeader("Range", "bytes=0-${got - 1}")
            nextRetryAfter?.let { addHeader("Retry-After", it) }
            nextRetryAfter = null
        }
    }

    /** thumbnails.set keeps the image it got. */
    private fun thumbnail(method: String, url: URI, request: MockLowLevelHttpRequest): LowLevelHttpResponse {
        requests += "$method $url"
        thumbnailAnswers.poll()?.let { (status, body) ->
            if (status == 0) throw java.net.SocketTimeoutException("Read timed out")
            return json(status, body)
        }
        val bytes = ByteArrayOutputStream().also { request.streamingContent.writeTo(it) }.toByteArray()
        thumbnails += Thumbnail(parameters(url.rawQuery), request.contentType, bytes)
        return json(200, """{"kind":"youtube#thumbnailSetResponse","items":[]}""")
    }

    /** videos.list by id gives the stored video or none; videos.update stores the body it got and answers with it. */
    private fun video(method: String, url: URI, body: String): LowLevelHttpResponse {
        if (method == "PUT") {
            val id = GsonFactory.getDefaultInstance().fromString(body, Video::class.java).id
            videos[id] = body
            return json(200, body)
        }
        val items = parameters(url.rawQuery)["id"]?.let { videos[it] }?.let { listOf(it) }.orEmpty()
        return json(200, """{"kind":"youtube#videoListResponse","items":[${items.joinToString(",")}]}""")
    }

    /**
     * playlistItems.insert keeps the item it got and answers with it; playlists.list with mine=true gives one page of
     * [channelPlaylists] and the token of the next page ("page-<first index>").
     */
    private fun playlists(method: String, url: URI, body: String): LowLevelHttpResponse {
        if (method == "POST" && url.path == "/youtube/v3/playlistItems") {
            playlistItems += body
            return json(200, body)
        }
        val query = parameters(url.rawQuery)
        if (method == "GET" && url.path == "/youtube/v3/playlists" && query["mine"] == "true") {
            val first = query["pageToken"]?.removePrefix("page-")?.toInt() ?: 0
            val size = minOf(playlistPageSize, query["maxResults"]?.toInt() ?: 5)
            val page = channelPlaylists.drop(first).take(size)
            val next = (first + size).takeIf { it < channelPlaylists.size }?.let { ""","nextPageToken":"page-$it"""" }.orEmpty()
            return json(200, """{"kind":"youtube#playlistListResponse","items":[${page.joinToString(",")}]$next}""")
        }
        return json(404, """{"error":"unexpected $method $url"}""")
    }

    /** The upload of the session in [url]'s upload_id ("session-<number>"), unless it expired or never existed. */
    /** users.messages.send keeps the message and answers like Gmail ("SENT"); [mailAnswers] replace that answer. */
    private fun gmail(method: String, body: String, authorization: String?): LowLevelHttpResponse {
        mailAnswers.poll()?.let { (status, answer) ->
            if (status == 0) throw java.net.SocketTimeoutException("Read timed out")
            return json(status, answer)
        }
        if (method != "POST") return json(400, """{"error":"unexpected $method"}""")
        val raw = Regex("\"raw\"\\s*:\\s*\"([^\"]*)\"").find(body)?.groupValues?.get(1) ?: return json(400, """{"error":"no raw"}""")
        sentMails += String(Base64.getUrlDecoder().decode(raw)) to authorization
        return json(200, """{"id":"mail-${sentMails.size}","threadId":"t","labelIds":["SENT"]}""")
    }

    /** videoCategories.list for a region in a language, i18nLanguages.list in a language; snippet only. */
    private fun catalog(method: String, url: URI): LowLevelHttpResponse {
        val query = parameters(url.rawQuery)
        if (method != "GET" || query["part"] != "snippet") return json(400, """{"error":"unexpected $method $url"}""")
        val items = when (url.path) {
            "/youtube/v3/videoCategories" -> categories["${query["regionCode"]} ${query["hl"]}"]
            else -> languages[query["hl"]]
        }
        return json(200, """{"items":[${items.orEmpty().joinToString(",")}]}""")
    }

    private fun sessionOf(url: URI): Upload? {
        val id = parameters(url.rawQuery)["upload_id"] ?: return null
        if (id in expired) return null
        return id.removePrefix("session-").toIntOrNull()?.let { uploads.getOrNull(it - 1) }
    }

    /** The session ids YouTube no longer knows. */
    val expired: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())

    /** A session of which YouTube already has [received], as an earlier run left it; gives its address. */
    fun sessionWith(received: ByteArray): String {
        uploads += Upload(emptyMap(), emptyMap(), "").also { it.received.write(received) }
        return "https://youtube.googleapis.com$UPLOAD_PATH?uploadType=resumable&upload_id=session-${uploads.size}"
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
        const val THUMBNAIL_PATH = "/upload/youtube/v3/thumbnails/set"
        const val GMAIL_SEND_PATH = "/gmail/v1/users/me/messages/send"
        val CATALOG_PATHS = setOf("/youtube/v3/videoCategories", "/youtube/v3/i18nLanguages")

        /** The parameters of a query or form; a repeated one (part=a&part=b) gives its values joined by commas. */
        fun parameters(query: String?): Map<String, String> = query.orEmpty().split("&").filter { "=" in it }
            .map { it.split("=", limit = 2).map { part -> URLDecoder.decode(part, Charsets.UTF_8) } }
            .groupBy({ it[0] }, { it[1] })
            .mapValues { (_, values) -> values.joinToString(",") }
    }
}
