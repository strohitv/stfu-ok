package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.Playlist

/** Outbound port: the cached playlists of each account (DEC Q50); account-scoped. */
interface PlaylistRepository {
    /** The cached playlists of [accountId] in YouTube's order; empty before the first refresh. */
    fun findByAccount(accountId: AccountId): List<Playlist>

    /** Replaces the whole cached list of [accountId]. */
    fun replace(accountId: AccountId, playlists: List<Playlist>)
}
