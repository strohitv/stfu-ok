package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.Playlist
import ink.stroh.stfuok.core.port.outbound.PlaylistListing
import ink.stroh.stfuok.core.port.outbound.PlaylistSourcePort

/** Lists the playlists set per account; [failing] makes every listing return it instead. */
class FakePlaylistSource : PlaylistSourcePort {
    val playlists = mutableMapOf<AccountId, List<Playlist>>()
    var failing: PlaylistListing? = null

    /** The accounts listed so far, in order. */
    val listed = mutableListOf<AccountId>()

    override fun list(accountId: AccountId): PlaylistListing {
        listed += accountId
        return failing ?: PlaylistListing.Listed(playlists[accountId].orEmpty())
    }
}
