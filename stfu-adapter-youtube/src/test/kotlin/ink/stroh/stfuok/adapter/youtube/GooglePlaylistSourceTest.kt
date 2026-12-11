package ink.stroh.stfuok.adapter.youtube

import com.google.api.client.auth.oauth2.StoredCredential
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.Playlist
import ink.stroh.stfuok.core.port.outbound.PlaylistListing
import ink.stroh.stfuok.core.port.outbound.SignedInChannel
import ink.stroh.stfuok.testkit.InMemoryCredentialStore
import java.net.URI
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals

/** The playlist listing on the mock transport (analysis/03 Y12, DEC Q50). */
class GooglePlaylistSourceTest {

    private val google = FakeGoogle(SignedInChannel("UC-1", "Channel one", "DE"), "sender@example.com")
    private val credentials = InMemoryCredentialStore().also { store ->
        CredentialDataStore.forChannels(store).set(
            "UC-1",
            StoredCredential().setAccessToken("access-1").setRefreshToken("refresh-1").setExpirationTimeMilliseconds(Long.MAX_VALUE / 2),
        )
    }
    private val client = ClientLookup.Configured(GoogleClient("id-1.apps.googleusercontent.com", "secret-1"))
    private val source = GooglePlaylistSource(
        GoogleAuthorization({ client }, credentials, google, GoogleTimeouts(Duration.ofSeconds(20), Duration.ofSeconds(60))),
    )

    private fun playlist(number: Int) = """{"kind":"youtube#playlist","id":"PL-$number","snippet":{"title":"Liste $number"}}"""

    /** "<method> <path> <sorted query>" of each call to Google. */
    private fun calls() = google.requests.map { request ->
        val url = URI(request.split(" ")[1])
        "${request.substringBefore(' ')} ${url.path} " + FakeGoogle.parameters(url.rawQuery).toSortedMap().map { (k, v) -> "$k=$v" }.joinToString(" ")
    }

    /** analysis/03 Y12: every page, 50 asked for at a time; YouTube may give fewer. */
    @Test
    fun everyPageIsListed() {
        google.playlistPageSize = 2
        google.channelPlaylists += (1..5).map(::playlist)

        val listing = source.list(AccountId("UC-1"))

        assertEquals(PlaylistListing.Listed((1..5).map { Playlist("PL-$it", "Liste $it", null) }), listing)
        assertEquals(
            listOf("", " pageToken=page-2", " pageToken=page-4").map { "GET /youtube/v3/playlists maxResults=50 mine=true$it part=snippet" },
            calls(),
        )
    }

    private fun error(status: Int, reason: String, message: String = reason) =
        status to """{"error":{"code":$status,"message":"$message","errors":[{"reason":"$reason","message":"$message"}]}}"""

    /**
     * DEC Q50: the core keeps the old list on any failure; quota, a refused token and anything else are told apart.
     * Never an exception.
     */
    @Test
    fun youTubesAnswersMapToTheListingsFailures() {
        val cases = listOf(
            error(403, "quotaExceeded") to "QuotaExceeded",
            error(403, "channelSuspended", "suspended") to "Failed(reason=403 channelSuspended: suspended)",
            error(503, "backendError", "Backend Error") to "Failed(reason=503 backendError: Backend Error)",
            (0 to "") to "Failed(reason=SocketTimeoutException: Read timed out)",
        )

        val listings = cases.map { (answer, _) ->
            google.playlistAnswers += answer
            source.list(AccountId("UC-1")).toString()
        }

        assertEquals(cases.map { it.second }, listings)
    }

    /** DEC Q33e: a token Google refuses, even after a refresh, or none at all needs a new sign-in. */
    @Test
    fun aRefusedTokenOrNoTokenEndsAsAuthorizationFailed() {
        google.playlistAnswers += error(401, "authError", "Invalid Credentials")
        google.tokenFailure = 400 to """{"error":"invalid_grant","error_description":"Token has been expired or revoked."}"""

        val listings = listOf(source.list(AccountId("UC-1")), source.list(AccountId("UC-unknown")))

        assertEquals(
            listOf(
                PlaylistListing.AuthorizationFailed("401 authError: Invalid Credentials"),
                PlaylistListing.AuthorizationFailed("no token stored"),
            ),
            listings,
        )
    }
}
