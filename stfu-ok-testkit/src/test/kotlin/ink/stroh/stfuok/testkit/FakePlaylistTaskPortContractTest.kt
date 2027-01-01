package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.PlaylistTaskPort

class FakePlaylistTaskPortContractTest : PlaylistTaskPortContract() {
    override fun port(): PlaylistTaskPort = FakePlaylistTaskPort().apply { link(LINKED) }

    override fun notSetUp(): PlaylistTaskPort = FakePlaylistTaskPort().apply { setUp = false }
}
