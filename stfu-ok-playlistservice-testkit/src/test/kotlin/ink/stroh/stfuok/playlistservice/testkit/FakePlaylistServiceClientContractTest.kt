package ink.stroh.stfuok.playlistservice.testkit

/** PS6 item 25: the client contract on the fake. */
class FakePlaylistServiceClientContractTest : PlaylistServiceClientContract() {
    private val fake = FakePlaylistServiceClient()

    override fun client() = fake

    override val serviceClientId = FakePlaylistServiceClient.CLIENT_ID

    override fun accessKey() = fake.accessKey

    override fun clientWithKey(key: String) = fake.withKey(key)

    override val youTube get() = fake.youTube
}
