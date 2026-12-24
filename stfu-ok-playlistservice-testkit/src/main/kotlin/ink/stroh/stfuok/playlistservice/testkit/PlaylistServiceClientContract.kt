package ink.stroh.stfuok.playlistservice.testkit

import ink.stroh.stfuok.playlistservice.api.ChannelJson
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
}
