package ink.stroh.stfuok.adapter.youtube

import com.google.api.client.auth.oauth2.StoredCredential
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.Playlist
import ink.stroh.stfuok.core.port.outbound.SignedInChannel
import ink.stroh.stfuok.testkit.InMemoryCredentialStore
import ink.stroh.stfuok.testkit.PlaylistSourceContract
import java.time.Duration

class GooglePlaylistSourceContractTest : PlaylistSourceContract() {
    private val google = FakeGoogle(SignedInChannel("UC-contract", "Vertrag", "DE"), "sender@example.com")
    private val credentials = InMemoryCredentialStore().also { store ->
        CredentialDataStore.forChannels(store).set(
            "UC-contract",
            StoredCredential().setAccessToken("access-1").setRefreshToken("refresh-1").setExpirationTimeMilliseconds(Long.MAX_VALUE / 2),
        )
    }
    private val client = ClientLookup.Configured(GoogleClient("id-1.apps.googleusercontent.com", "secret-1"))

    override val source = GooglePlaylistSource(
        GoogleAuthorization({ client }, credentials, google, GoogleTimeouts(Duration.ofSeconds(20), Duration.ofSeconds(60))),
    )

    override fun channelHas(account: AccountId, playlists: List<Playlist>) {
        google.channelPlaylists.clear()
        google.channelPlaylists += playlists.map { playlist ->
            val published = playlist.publishedAt?.let { ""","publishedAt":"$it"""" }.orEmpty()
            """{"kind":"youtube#playlist","id":"${playlist.id}","snippet":{"title":"${playlist.title}"$published}}"""
        }
    }
}
