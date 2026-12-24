package ink.stroh.stfuok.playlistservice.testkit

/** PS6 item 25: the client contract on the fake. */
class FakePlaylistServiceClientContractTest : PlaylistServiceClientContract() {
    private val fake = FakePlaylistServiceClient()

    override fun client() = fake
}
