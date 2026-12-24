package ink.stroh.stfuok.playlistservice.adapter.youtube

import com.google.api.client.auth.oauth2.ClientParametersAuthentication
import com.google.api.client.auth.oauth2.RefreshTokenRequest
import com.google.api.client.auth.oauth2.TokenResponseException
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeTokenRequest
import com.google.api.client.googleapis.auth.oauth2.GoogleOAuthConstants
import com.google.api.client.googleapis.json.GoogleJsonResponseException
import com.google.api.client.http.GenericUrl
import com.google.api.client.http.HttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.youtube.YouTube
import com.google.api.services.youtube.YouTubeScopes
import com.google.api.services.youtube.model.Playlist
import com.google.api.services.youtube.model.PlaylistItem
import com.google.api.services.youtube.model.PlaylistItemSnippet
import com.google.api.services.youtube.model.ResourceId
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
import java.util.concurrent.ConcurrentHashMap

/**
 * [YouTubePort] on Google's client library (PS4): redeems the sign-in the window made with the service's own copy
 * of the app's OAuth client (DEC Q279) and calls YouTube with the refresh token the token store keeps per channel.
 */
class GoogleYouTube(
    private val client: ServiceGoogleClient,
    private val tokens: TokenStore,
    private val transport: HttpTransport,
    private val clock: Clock,
    private val timeouts: ServiceTimeouts = ServiceTimeouts(),
) : YouTubePort {
    /** The sign-in per channel; access tokens are kept in memory only (PS4 P3). */
    private val sessions = ConcurrentHashMap<ChannelId, Session>()

    override fun link(request: LinkRequest): YouTubeResult<LinkedChannel> = classified { redeem(request) }

    private fun redeem(request: LinkRequest): YouTubeResult<LinkedChannel> {
        val answer = try {
            GoogleAuthorizationCodeTokenRequest(transport, JSON, client.id, client.secret, request.code, request.redirectUri)
                .set("code_verifier", request.codeVerifier)
                .setRequestInitializer(timeouts)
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
        val found = youTubeOf(answer.accessToken).channels().list(SNIPPET).setMine(true).execute().items?.firstOrNull()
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
    /** DEC Q284: one quota unit, the playlist items filtered by the video. */
    override fun contains(channel: ChannelId, playlistId: String, videoId: String): YouTubeResult<Boolean> = withChannel(channel) { youTube ->
        youTube.playlistItems().list(ID).setPlaylistId(playlistId).setVideoId(videoId).execute().items.orEmpty().isNotEmpty()
    }
    /** Without a position, so YouTube appends the video (PS4 P4). */
    override fun add(channel: ChannelId, playlistId: String, videoId: String): YouTubeResult<Unit> = withChannel(channel) { youTube ->
        val item = PlaylistItem().setSnippet(
            PlaylistItemSnippet().setPlaylistId(playlistId).setResourceId(ResourceId().setKind(VIDEO_KIND).setVideoId(videoId)),
        )
        youTube.playlistItems().insert(SNIPPET, item).execute()
        Unit
    }

    /**
     * Runs [call] with the YouTube client of [channel]'s stored sign-in. The access token is refreshed here, not by
     * the library, which would swallow a failed refresh and call YouTube without a token.
     */
    private fun <T> withChannel(channel: ChannelId, call: (YouTube) -> T): YouTubeResult<T> = classified {
        val refreshToken = tokens.load(channel) ?: run {
            sessions.remove(channel)
            return@classified YouTubeResult.Failed(YouTubeResult.Kind.REVOKED, "no sign-in stored for the channel")
        }
        // A changed refresh token means the channel was linked again: its old access token is dropped.
        val session = sessions.compute(channel) { _, cached -> cached?.takeIf { it.refreshToken == refreshToken } ?: Session(refreshToken, null) }!!
        val access = session.access?.takeIf { it.validAt(clock.instant()) } ?: refresh(channel, session)
        try {
            YouTubeResult.Ok(call(youTubeOf(access.value)))
        } catch (e: GoogleJsonResponseException) {
            // YouTube refused the access token before it expired: one refresh and one repeat, no more (PS4 P8).
            if (e.statusCode != 401) throw e
            YouTubeResult.Ok(call(youTubeOf(refresh(channel, sessions.getValue(channel)).value)))
        }
    }

    /** Gets a new access token; keeps a new refresh token if Google gave one (PS4 P3). */
    private fun refresh(channel: ChannelId, session: Session): AccessToken {
        val answer = RefreshTokenRequest(transport, JSON, GenericUrl(GoogleOAuthConstants.TOKEN_SERVER_URL), session.refreshToken)
            .setClientAuthentication(ClientParametersAuthentication(client.id, client.secret))
            .setRequestInitializer(timeouts)
            .execute()
        val access = AccessToken(answer.accessToken, clock.instant().plusSeconds(answer.expiresInSeconds ?: 0))
        val refreshToken = answer.refreshToken ?: session.refreshToken
        if (refreshToken != session.refreshToken) tokens.save(channel, refreshToken)
        sessions[channel] = Session(refreshToken, access)
        return access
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
    } catch (e: TokenResponseException) {
        // The refresh token was refused (expired or revoked): the channel needs a new sign-in (DEC Q283).
        if (e.statusCode >= 500) YouTubeResult.Failed(YouTubeResult.Kind.TEMPORARY, "Google's token endpoint answered ${e.statusCode}")
        else YouTubeResult.Failed(YouTubeResult.Kind.REVOKED, "Google refused the sign-in: ${tokenError(e)}")
    } catch (e: GoogleJsonResponseException) {
        failureOf(e)
    } catch (e: IOException) {
        YouTubeResult.Failed(YouTubeResult.Kind.TEMPORARY, "${e.javaClass.simpleName}: ${e.message}")
    }

    /** YouTube's answer by status and reason (PS4 P6); the text is "<status> <reason>: <YouTube's message>". */
    private fun failureOf(e: GoogleJsonResponseException): YouTubeResult.Failed {
        val reason = e.details?.errors?.firstOrNull()?.reason
        val kind = when {
            e.statusCode == 403 && reason in QUOTA_REASONS -> YouTubeResult.Kind.QUOTA
            e.statusCode == 401 -> YouTubeResult.Kind.REVOKED
            e.statusCode >= 500 || e.statusCode in TEMPORARY_STATUS -> YouTubeResult.Kind.TEMPORARY
            e.statusCode == 403 && reason in RATE_LIMIT_REASONS -> YouTubeResult.Kind.TEMPORARY
            else -> YouTubeResult.Kind.PERMANENT
        }
        return YouTubeResult.Failed(kind, "${e.statusCode} $reason: ${e.details?.message}")
    }

    /** Google's error code and description of a token answer, or the status; never a token. */
    private fun tokenError(e: TokenResponseException): String =
        e.details?.let { "${it.error} ${it.errorDescription.orEmpty()}".trim() } ?: "HTTP ${e.statusCode}"

    private fun youTubeOf(accessToken: String): YouTube = YouTube.Builder(transport, JSON) { request ->
        request.headers.authorization = "Bearer $accessToken"
        timeouts.initialize(request)
    }.setApplicationName(APPLICATION).build()

    /** A channel's refresh token and, once refreshed, its access token. */
    private class Session(val refreshToken: String, val access: AccessToken?)

    /** An access token; it is refreshed a minute before it expires. */
    private class AccessToken(val value: String, private val expiresAt: Instant) {
        fun validAt(now: Instant) = now.isBefore(expiresAt.minusSeconds(60))
    }

    private companion object {
        val JSON: GsonFactory = GsonFactory.getDefaultInstance()
        val SNIPPET = listOf("snippet")
        val ID = listOf("id")
        /** The most YouTube gives per page. */
        const val PAGE_SIZE = 50L
        val SNIPPET_STATUS = listOf("snippet", "status")
        const val VIDEO_KIND = "youtube#video"
        val QUOTA_REASONS = setOf("quotaExceeded", "dailyLimitExceeded")
        val RATE_LIMIT_REASONS = setOf("rateLimitExceeded", "userRateLimitExceeded")

        /** 409: YouTube's "aborted" on concurrent playlist inserts; 429: too many requests (PS4 P6). */
        val TEMPORARY_STATUS = setOf(409, 429)
        const val APPLICATION = "stfu-ok-playlistservice"
    }
}
