package ink.stroh.stfuok.playlistservice.adapter.youtube

import com.google.api.client.auth.oauth2.BearerToken
import com.google.api.client.auth.oauth2.ClientParametersAuthentication
import com.google.api.client.auth.oauth2.Credential
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeTokenRequest
import com.google.api.client.googleapis.auth.oauth2.GoogleOAuthConstants
import com.google.api.client.http.HttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.youtube.YouTube
import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.LinkRequest
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistInfo
import ink.stroh.stfuok.playlistservice.core.domain.VideoInfo
import ink.stroh.stfuok.playlistservice.core.port.outbound.LinkedChannel
import ink.stroh.stfuok.playlistservice.core.port.outbound.TokenStore
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubePort
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import java.time.Clock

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

    override fun link(request: LinkRequest): YouTubeResult<LinkedChannel> {
        val answer = GoogleAuthorizationCodeTokenRequest(transport, JSON, client.id, client.secret, request.code, request.redirectUri)
            .set("code_verifier", request.codeVerifier)
            .execute()
        val credential = credential().setFromTokenResponse(answer)
        val found = youTubeOf(credential).channels().list(SNIPPET).setMine(true).execute().items.first()
        return YouTubeResult.Ok(LinkedChannel(found.id, found.snippet.title, answer.refreshToken))
    }

    override fun playlists(channel: ChannelId): YouTubeResult<List<PlaylistInfo>> = todo
    override fun video(channel: ChannelId, videoId: String): YouTubeResult<VideoInfo?> = todo
    override fun playlist(channel: ChannelId, playlistId: String): YouTubeResult<PlaylistInfo?> = todo
    override fun contains(channel: ChannelId, playlistId: String, videoId: String): YouTubeResult<Boolean> = todo
    override fun add(channel: ChannelId, playlistId: String, videoId: String): YouTubeResult<Unit> = todo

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
        const val APPLICATION = "stfu-ok-playlistservice"
    }
}
