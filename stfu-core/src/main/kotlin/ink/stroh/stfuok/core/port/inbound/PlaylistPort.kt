package ink.stroh.stfuok.core.port.inbound

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.Playlist

/** Inbound port for the channel's playlists that templates and videos choose from (ADD 6, DEC Q50). */
interface PlaylistPort {
    /** The cached playlists of [accountId] in YouTube's order. */
    @RequiresPermission(Permission.READ)
    fun playlists(caller: CallerContext, accountId: AccountId): UseCaseResult<List<Playlist>>

    /** Loads the playlists from YouTube; only a success replaces the cached list. */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun refreshPlaylists(caller: CallerContext, accountId: AccountId): UseCaseResult<List<Playlist>>
}
