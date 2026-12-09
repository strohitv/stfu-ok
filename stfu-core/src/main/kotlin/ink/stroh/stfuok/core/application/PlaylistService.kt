package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.Playlist
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.PlaylistPort
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.PlaylistListing
import ink.stroh.stfuok.core.port.outbound.PlaylistRepository
import ink.stroh.stfuok.core.port.outbound.PlaylistSourcePort

/** The cached playlists of each account and their refresh from YouTube (ADD 6, analysis/03 3.1, DEC Q50). */
class PlaylistService(
    private val source: PlaylistSourcePort,
    private val repository: PlaylistRepository,
) : PlaylistPort {
    override fun playlists(caller: CallerContext, accountId: AccountId): UseCaseResult<List<Playlist>> =
        UseCaseResult.Success(repository.findByAccount(accountId))

    override fun refreshPlaylists(caller: CallerContext, accountId: AccountId): UseCaseResult<List<Playlist>> {
        val listing = source.list(accountId)
        if (listing !is PlaylistListing.Listed) return UseCaseResult.Failure(UseCaseError(ErrorCode.YOUTUBE_QUOTA_EXCEEDED))
        repository.replace(accountId, listing.playlists)
        return UseCaseResult.Success(listing.playlists)
    }
}
