package ink.stroh.stfuok.playlistservice.adapter.youtube

import com.google.api.client.http.LowLevelHttpRequest
import com.google.api.client.http.LowLevelHttpResponse
import com.google.api.client.testing.http.MockHttpTransport
import com.google.api.client.testing.http.MockLowLevelHttpRequest
import com.google.api.client.testing.http.MockLowLevelHttpResponse
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URLDecoder
import java.util.Collections
import java.util.Queue
import java.util.concurrent.ConcurrentLinkedQueue

/**
 * Google's token endpoint and the YouTube calls of the playlist service, on the library's mock transport: no real
 * Google call. [requests] keeps "<method> <path>?<query> <form or body>" of every call.
 */
class FakeServiceGoogle : MockHttpTransport() {
    val requests: MutableList<String> = Collections.synchronizedList(mutableListOf())

    /** Every YouTube call as "<method> <path>" with its decoded query, in order. */
    val calls: MutableList<Pair<String, Map<String, String>>> = Collections.synchronizedList(mutableListOf())

    /** The Authorization header of every YouTube call, in order. */
    val authorizations: MutableList<String?> = Collections.synchronizedList(mutableListOf())

    /** The connect and read timeout in milliseconds of every call. */
    val timeouts: MutableList<Pair<Int, Int>> = Collections.synchronizedList(mutableListOf())

    /** The forms the token endpoint got, decoded, in order. */
    val tokenForms: MutableList<Map<String, String>> = Collections.synchronizedList(mutableListOf())

    /** Answers (status, body) that replace the next token endpoint answers; status 0 drops the connection. */
    val tokenAnswers: Queue<Pair<Int, String>> = ConcurrentLinkedQueue()

    /** Answers (status, body) that replace the next YouTube answers; status 0 drops the connection. */
    val answers: Queue<Pair<Int, String>> = ConcurrentLinkedQueue()

    /** The refresh token a code exchange gives; null: none in the answer. */
    var codeRefreshToken: String? = "1//refresh-from-code"

    /** The refresh token a refresh gives in addition to the access token; usually none. */
    var refreshedRefreshToken: String? = null

    /** The scopes a code exchange reports as granted. */
    var grantedScope: String? = "https://www.googleapis.com/auth/youtube"

    /** How long an access token lives, in seconds. */
    var expiresIn = 3600

    /** The channel of the signed-in Google account as (id, title); null: the account has no channel. */
    var channel: Pair<String, String>? = "UC-fake" to "Fake-Kanal"

    /** The videos as YouTube's JSON, by id. */
    val videos: MutableMap<String, String> = Collections.synchronizedMap(mutableMapOf())

    /** The channel's own playlists as (id, title), in YouTube's order. */
    val playlists: MutableList<Pair<String, String>> = Collections.synchronizedList(mutableListOf())

    /** At most this many playlists per page; YouTube may give fewer than asked for. */
    var playlistPageSize = 50

    /** What each playlist holds: playlist id to video ids, in order. */
    val contents: MutableMap<String, MutableList<String>> = Collections.synchronizedMap(mutableMapOf())

    /** The bodies of the playlist items inserted so far. */
    val inserted: MutableList<String> = Collections.synchronizedList(mutableListOf())

    private var issued = 0

    /** The access tokens the token endpoint gave, in order. */
    val accessTokens: MutableList<String> = Collections.synchronizedList(mutableListOf())

    override fun buildRequest(method: String, url: String): LowLevelHttpRequest = object : MockLowLevelHttpRequest(url) {
        override fun setTimeout(connectTimeout: Int, readTimeout: Int) {
            timeouts += connectTimeout to readTimeout
        }

        override fun execute(): LowLevelHttpResponse {
            val uri = URI(url)
            val body = contentAsString
            requests += "$method ${uri.path}${uri.rawQuery?.let { "?$it" }.orEmpty()} $body".trim()
            if (url == TOKEN_URL) return token(parameters(body))
            authorizations += getFirstHeaderValue("Authorization")
            calls += "$method ${uri.path}" to parameters(uri.rawQuery)
            answers.poll()?.let { (status, answer) -> return scripted(status, answer) }
            val bearer = getFirstHeaderValue("Authorization")?.removePrefix("Bearer ")
            if (bearer !in accessTokens) return json(401, error(401, "authError", "Invalid Credentials").second)
            return youTube(method, uri.path, parameters(uri.rawQuery), body)
        }
    }

    private fun token(form: Map<String, String>): LowLevelHttpResponse {
        tokenForms += form
        tokenAnswers.poll()?.let { (status, answer) -> return scripted(status, answer) }
        val access = "ya29.access-${++issued}".also { accessTokens += it }
        val refresh = if (form["grant_type"] == "authorization_code") codeRefreshToken else refreshedRefreshToken
        val fields = listOfNotNull(
            """"access_token":"$access"""",
            """"token_type":"Bearer"""",
            """"expires_in":$expiresIn""",
            refresh?.let { """"refresh_token":"$it"""" },
            grantedScope?.takeIf { form["grant_type"] == "authorization_code" }?.let { """"scope":"$it"""" },
        )
        return json(200, fields.joinToString(",", "{", "}"))
    }

    private fun youTube(method: String, path: String, query: Map<String, String>, body: String): LowLevelHttpResponse = when {
        method == "GET" && path == "/youtube/v3/channels" ->
            items(listOfNotNull(channel?.let { (id, title) -> """{"id":"$id","snippet":{"title":"$title"}}""" }))
        method == "GET" && path == "/youtube/v3/videos" -> items(listOfNotNull(videos[query["id"]]))
        method == "GET" && path == "/youtube/v3/playlists" && query["id"] != null ->
            items(playlists.filter { it.first == query["id"] }.map(::playlistJson))
        method == "GET" && path == "/youtube/v3/playlists" -> playlistPage(query["pageToken"]?.toInt() ?: 0)
        method == "GET" && path == "/youtube/v3/playlistItems" -> {
            val held = contents[query["playlistId"]].orEmpty().filter { it == query["videoId"] }
            items(held.map { """{"id":"item-${query["playlistId"]}-$it"}""" })
        }
        method == "POST" && path == "/youtube/v3/playlistItems" -> {
            inserted += body
            val playlist = Regex("\"playlistId\"\\s*:\\s*\"([^\"]+)\"").find(body)!!.groupValues[1]
            val video = Regex("\"videoId\"\\s*:\\s*\"([^\"]+)\"").find(body)!!.groupValues[1]
            contents.getOrPut(playlist) { mutableListOf() } += video
            json(200, """{"kind":"youtube#playlistItem","id":"item-$playlist-$video"}""")
        }
        else -> json(404, """{"error":{"code":404,"message":"unexpected $method $path","errors":[{"reason":"notFound"}]}}""")
    }

    private fun playlistPage(start: Int): LowLevelHttpResponse {
        val page = playlists.drop(start).take(playlistPageSize)
        val next = (start + page.size).takeIf { it < playlists.size }?.let { ""","nextPageToken":"$it"""" }.orEmpty()
        return json(200, """{"items":[${page.joinToString(",", transform = ::playlistJson)}]$next}""")
    }

    private fun playlistJson(playlist: Pair<String, String>) =
        """{"kind":"youtube#playlist","id":"${playlist.first}","snippet":{"title":"${playlist.second}"}}"""

    private fun items(items: List<String>) = json(200, """{"items":[${items.joinToString(",")}]}""")

    private fun scripted(status: Int, body: String): LowLevelHttpResponse {
        if (status == 0) throw SocketTimeoutException("Read timed out")
        return json(status, body)
    }

    private fun json(status: Int, body: String): LowLevelHttpResponse =
        MockLowLevelHttpResponse().setStatusCode(status).setContentType("application/json; charset=UTF-8").setContent(body)

    /** The decoded parameters; a repeated one (as the library sends lists) becomes one comma-separated value. */
    private fun parameters(text: String?): Map<String, String> = text.orEmpty().split('&').filter { '=' in it }
        .map { pair -> pair.split('=', limit = 2).let { decode(it[0]) to decode(it[1]) } }
        .groupBy({ it.first }, { it.second }).mapValues { it.value.joinToString(",") }

    private fun decode(text: String) = URLDecoder.decode(text, Charsets.UTF_8)

    companion object {
        const val TOKEN_URL = "https://oauth2.googleapis.com/token"

        /** A YouTube error answer as Google sends it. */
        fun error(status: Int, reason: String, message: String = "the message of $reason") =
            status to """{"error":{"code":$status,"message":"$message","errors":[{"reason":"$reason","message":"$message"}]}}"""
    }
}
