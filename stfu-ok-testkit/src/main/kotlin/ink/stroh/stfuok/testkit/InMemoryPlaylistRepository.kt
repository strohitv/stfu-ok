package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.Playlist
import ink.stroh.stfuok.core.port.outbound.PlaylistRepository

class InMemoryPlaylistRepository : PlaylistRepository {
    private val playlists = mutableMapOf<AccountId, List<Playlist>>()

    override fun findByAccount(accountId: AccountId): List<Playlist> = playlists[accountId].orEmpty()

    override fun replace(accountId: AccountId, playlists: List<Playlist>) {
        this.playlists[accountId] = playlists.toList()
    }
}
