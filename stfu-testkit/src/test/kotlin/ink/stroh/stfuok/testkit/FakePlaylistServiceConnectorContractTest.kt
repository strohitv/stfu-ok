package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.PlaylistServiceConnector

class FakePlaylistServiceConnectorContractTest : PlaylistServiceConnectorContract() {
    override fun connector(): PlaylistServiceConnector = FakePlaylistServiceConnector()
}
