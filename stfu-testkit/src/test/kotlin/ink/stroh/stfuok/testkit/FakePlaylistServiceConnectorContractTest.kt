package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.PlaylistServiceConnector

class FakePlaylistServiceConnectorContractTest : PlaylistServiceConnectorContract() {
    override fun connector(): PlaylistServiceConnector = FakePlaylistServiceConnector()
    override val address = "playlists.example.org"
    override val accessKey = FakePlaylistServiceConnector.ACCESS_KEY
    override val version = FakePlaylistServiceConnector.VERSION
}
