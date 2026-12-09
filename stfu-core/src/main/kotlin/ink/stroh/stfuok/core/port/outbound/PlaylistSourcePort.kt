package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.Playlist

/**
 * Outbound port: lists all pages of the channel's own playlists from YouTube (analysis/03 Y12, DEC Q50).
 * Its contract test comes with the YouTube adapter.
 */
interface PlaylistSourcePort {
    fun list(accountId: AccountId): PlaylistListing
}

sealed interface PlaylistListing {
    data class Listed(val playlists: List<Playlist>) : PlaylistListing

    data object QuotaExceeded : PlaylistListing

    data class AuthorizationFailed(val reason: String) : PlaylistListing

    /** Any other failure; [reason] is for the log. */
    data class Failed(val reason: String) : PlaylistListing
}
