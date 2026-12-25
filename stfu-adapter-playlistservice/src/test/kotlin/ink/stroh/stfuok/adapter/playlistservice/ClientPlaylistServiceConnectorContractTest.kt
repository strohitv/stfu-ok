package ink.stroh.stfuok.adapter.playlistservice

import ink.stroh.stfuok.core.port.outbound.PlaylistServiceConnector
import ink.stroh.stfuok.playlistservice.testkit.FakePlaylistServiceClient
import ink.stroh.stfuok.testkit.PlaylistServiceConnectorContract

/** The contract on the adapter, with the PS6 fake client as the service. */
class ClientPlaylistServiceConnectorContractTest : PlaylistServiceConnectorContract() {
    private val service = FakePlaylistServiceClient()

    override fun connector(): PlaylistServiceConnector = ClientPlaylistServiceConnector { connection -> service.withKey(connection.accessKey) }
}
