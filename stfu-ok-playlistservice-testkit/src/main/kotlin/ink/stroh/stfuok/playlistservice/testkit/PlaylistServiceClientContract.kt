package ink.stroh.stfuok.playlistservice.testkit

import ink.stroh.stfuok.playlistservice.api.ChannelJson
import ink.stroh.stfuok.playlistservice.api.LinkJson
import ink.stroh.stfuok.playlistservice.api.PlaylistJson
import ink.stroh.stfuok.playlistservice.core.domain.ChannelId
import ink.stroh.stfuok.playlistservice.core.domain.PlaylistInfo
import ink.stroh.stfuok.playlistservice.core.port.outbound.LinkedChannel
import ink.stroh.stfuok.playlistservice.core.port.outbound.YouTubeResult
import ink.stroh.stfuok.playlistservice.client.ClientError
import ink.stroh.stfuok.playlistservice.client.ClientResult
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * PS6 items 22-26, P8: what every implementation of the client port does, run on the fake (unit test) and on the HTTP
 * client against the real service (IT). Each test starts with a service without channels and tasks.
 */
abstract class PlaylistServiceClientContract {
    /** A client of the service with its current access key. */
    protected abstract fun client(): PlaylistServiceClient

    /** A client of the service that presents [key]. */
    protected abstract fun clientWithKey(key: String): PlaylistServiceClient

    /** The service's YouTube: scripts sign-ins, videos and playlists. */
    protected abstract val youTube: FakeYouTube

    protected fun <T> ok(result: ClientResult<T>): T = assertIs<ClientResult.Success<T>>(result, "$result").value

    @Test
    fun theServiceSpeaksApiVersionOneAndHasNoChannelsAtFirst() {
        assertEquals(1, ok(client().version()).apiVersion)
        assertEquals(emptyList<ChannelJson>(), ok(client().channels()))
    }

    protected val signIn = LinkJson("auth-code", "pkce-verifier", "http://127.0.0.1:50123/")

    /** Links the channel "Kanal" (UC-1) as the window does after the user signed in (DEC Q279). */
    protected fun linkChannel(): ChannelJson {
        youTube.linkAnswer = YouTubeResult.Ok(LinkedChannel("UC-1", "Kanal", "1//refresh"))
        return ok(client().link(signIn))
    }

    @Test
    fun aLinkedChannelIsListed() {
        val channel = linkChannel()

        assertEquals("Kanal", channel.title)
        assertEquals("UC-1", channel.youTubeChannelId)
        assertEquals(false, channel.needsSignIn)
        assertEquals(listOf(channel), ok(client().channels()))
    }

    /** The error code of a call that failed with a service error. */
    protected fun code(result: ClientResult<*>): String =
        assertIs<ClientError.ServiceError>(assertIs<ClientResult.Failure>(result, "$result").error).code

    @Test
    fun aRefusedSignInIsSignInFailedAndLinksNothing() {
        youTube.linkAnswer = YouTubeResult.Failed(YouTubeResult.Kind.PERMANENT, "invalid_grant")

        assertEquals("SIGN_IN_FAILED", code(client().link(signIn)))
        assertEquals(emptyList<ChannelJson>(), ok(client().channels()))
    }

    @Test
    fun theChannelsPlaylistsAreReadAndAnUnknownChannelIsNotFound() {
        val channel = linkChannel()
        youTube.playlists[ChannelId(channel.id)] = YouTubeResult.Ok(listOf(PlaylistInfo("PL-1", "Musik"), PlaylistInfo("PL-2", "Spiele")))

        assertEquals(listOf(PlaylistJson("PL-1", "Musik"), PlaylistJson("PL-2", "Spiele")), ok(client().playlists(channel.id)))
        assertEquals("CHANNEL_NOT_FOUND", code(client().playlists(channel.id + 99)))
    }

    @Test
    fun unlinkRemovesTheChannelAndAnUnknownOneIsNotFound() {
        val channel = linkChannel()

        assertEquals(Unit, ok(client().unlink(channel.id)))
        assertEquals(emptyList<ChannelJson>(), ok(client().channels()))
        assertEquals("CHANNEL_NOT_FOUND", code(client().unlink(channel.id)))
    }
}
