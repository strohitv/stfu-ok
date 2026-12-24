package ink.stroh.stfuok.playlistservice.adapter.youtube

import com.google.api.client.auth.oauth2.BearerToken
import com.google.api.client.auth.oauth2.ClientParametersAuthentication
import com.google.api.client.auth.oauth2.Credential
import com.google.api.client.auth.oauth2.TokenResponseException
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeTokenRequest
import com.google.api.client.googleapis.auth.oauth2.GoogleOAuthConstants
import com.google.api.client.http.HttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.youtube.YouTube
import com.google.api.services.youtube.YouTubeScopes
import com.google.api.services.youtube.model.Playlist
import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistInfo
import ink.stroh.stfuok.playlistservice.core.domain.Privacy
import ink.stroh.stfuok.playlistservice.core.domain.VideoInfo
import ink.stroh.stfuok.playlistservice.core.port.outbound.LinkedChannel
import ink.stroh.stfuok.playlistservice.core.port.outbound.TokenStore
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubePort
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import java.io.IOException
import java.time.Clock
import java.time.Instant

/**
 * [YouTubePort] on Google's client library (PS4): redeems the sign-in the window made with the service's own copy
 * of the app's OAuth client (DEC Q279) and calls YouTube with the refresh token the token store keeps per channel.
 */
class GoogleYouTube(
    private val client: ServiceGoogleClient,
    private val tokens: TokenStore,
    private val transport: HttpTransport,
    private val clock: Clock,
) : YouTubePort {
    private val todo = YouTubeResult.Failed(YouTubeResult.Kind.PERMANENT, "not yet")

    override fun link(request: LinkRequest): YouTubeResult<LinkedChannel> = classified { redeem(request) }

    private fun redeem(request: LinkRequest): YouTubeResult<LinkedChannel> {
        val answer = try {
            GoogleAuthorizationCodeTokenRequest(transport, JSON, client.id, client.secret, request.code, request.redirectUri)
                .set("code_verifier", request.codeVerifier)
                .execute()
        } catch (e: TokenResponseException) {
            if (e.statusCode >= 500) throw e
            return YouTubeResult.Failed(YouTubeResult.Kind.PERMANENT, "Google refused the sign-in code: ${tokenError(e)}")
        }
        val refreshToken = answer.refreshToken
            ?: return YouTubeResult.Failed(YouTubeResult.Kind.PERMANENT, "offline access missing: Google gave no refresh token")
        if (YouTubeScopes.YOUTUBE !in answer.scope.orEmpty().split(' ')) {
            return YouTubeResult.Failed(YouTubeResult.Kind.PERMANENT, "YouTube permission not granted (DEC Q280)")
        }
        val credential = credential().setFromTokenResponse(answer)
        val found = youTubeOf(credential).channels().list(SNIPPET).setMine(true).execute().items?.firstOrNull()
            ?: return YouTubeResult.Failed(YouTubeResult.Kind.PERMANENT, "the Google account has no YouTube channel")
        return YouTubeResult.Ok(LinkedChannel(found.id, found.snippet.title, refreshToken))
    }

    override fun playlists(channel: ChannelId): YouTubeResult<List<PlaylistInfo>> = withChannel(channel) { youTube ->
        buildList {
            var page: String? = null
            do {
                val answer = youTube.playlists().list(SNIPPET).setMine(true).setMaxResults(PAGE_SIZE).setPageToken(page).execute()
                answer.items.orEmpty().mapTo(this, ::playlistInfoOf)
                page = answer.nextPageToken
            } while (page != null)
        }
    }
    override fun video(channel: ChannelId, videoId: String): YouTubeResult<VideoInfo?> = withChannel(channel) { youTube ->
        val found = youTube.videos().list(SNIPPET_STATUS).setId(listOf(videoId)).execute().items?.firstOrNull()
        if (found == null) null else VideoInfo(found.snippet.title, privacyOf(found.status.privacyStatus), found.status.publishAt?.let { Instant.ofEpochMilli(it.value) })
    }
    override fun playlist(channel: ChannelId, playlistId: String): YouTubeResult<PlaylistInfo?> = withChannel(channel) { youTube ->
        youTube.playlists().list(SNIPPET).setId(listOf(playlistId)).execute().items?.firstOrNull()
            ?.let(::playlistInfoOf)
    }
    override fun contains(channel: ChannelId, playlistId: String, videoId: String): YouTubeResult<Boolean> = todo
    override fun add(channel: ChannelId, playlistId: String, videoId: String): YouTubeResult<Unit> = todo

    /** Runs [call] with the YouTube client of [channel]'s stored sign-in. */
    private fun <T> withChannel(channel: ChannelId, call: (YouTube) -> T): YouTubeResult<T> = classified {
        val refreshToken = tokens.load(channel)
        YouTubeResult.Ok(call(youTubeOf(credential().setRefreshToken(refreshToken))))
    }

    private fun playlistInfoOf(found: Playlist) = PlaylistInfo(found.id, found.snippet?.title.orEmpty())

    private fun privacyOf(status: String?): Privacy = when (status) {
        "public" -> Privacy.PUBLIC
        "unlisted" -> Privacy.UNLISTED
        else -> Privacy.PRIVATE
    }

    /** Turns what Google's library throws into a failure of the right kind (DEC Q283, PS4 P6). */
    private inline fun <T> classified(call: () -> YouTubeResult<T>): YouTubeResult<T> = try {
        call()
    } catch (e: IOException) {
        YouTubeResult.Failed(YouTubeResult.Kind.TEMPORARY, "${e.javaClass.simpleName}: ${e.message}")
    }

    /** Google's error code and description of a token answer, or the status; never a token. */
    private fun tokenError(e: TokenResponseException): String =
        e.details?.let { "${it.error} ${it.errorDescription.orEmpty()}".trim() } ?: "HTTP ${e.statusCode}"

    /** A credential that refreshes itself at Google's token endpoint with the service's client. */
    private fun credential(): Credential = Credential.Builder(BearerToken.authorizationHeaderAccessMethod())
        .setTransport(transport)
        .setJsonFactory(JSON)
        .setTokenServerEncodedUrl(GoogleOAuthConstants.TOKEN_SERVER_URL)
        .setClientAuthentication(ClientParametersAuthentication(client.id, client.secret))
        .setClock { clock.millis() }
        .build()

    private fun youTubeOf(credential: Credential): YouTube =
        YouTube.Builder(transport, JSON, credential).setApplicationName(APPLICATION).build()

    private companion object {
        val JSON: GsonFactory = GsonFactory.getDefaultInstance()
        val SNIPPET = listOf("snippet")
        /** The most YouTube gives per page. */
        const val PAGE_SIZE = 50L
        val SNIPPET_STATUS = listOf("snippet", "status")
        const val APPLICATION = "stfu-ok-playlistservice"
    }
}
