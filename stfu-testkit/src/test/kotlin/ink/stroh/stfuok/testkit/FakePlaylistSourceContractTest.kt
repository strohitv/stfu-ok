package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.Playlist

class FakePlaylistSourceContractTest : PlaylistSourceContract() {
    override val source = FakePlaylistSource()

    override fun channelHas(account: AccountId, playlists: List<Playlist>) {
        source.playlists[account] = playlists
    }
}
