package ink.stroh.stfuok.adapter.playlistservice

import ink.stroh.stfuok.core.port.outbound.PlaylistServiceConnector
import ink.stroh.stfuok.playlistservice.testkit.FakePlaylistServiceClient
import ink.stroh.stfuok.testkit.PlaylistServiceConnectorContract

/** The contract on the adapter, with the PS6 fake client as the service. */
class ClientPlaylistServiceConnectorContractTest : PlaylistServiceConnectorContract() {
    private val service = FakePlaylistServiceClient()

    override fun connector(): PlaylistServiceConnector = ClientPlaylistServiceConnector { connection -> service.withKey(connection.accessKey) }
    override val address = "playlists.example.org"
    override val accessKey get() = service.accessKey
    override val version = "0.0.1-fake"
}
