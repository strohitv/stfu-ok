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
    private val log: System.Logger = System.getLogger(PlaylistService::class.java.name),
) : PlaylistPort {
    override fun playlists(caller: CallerContext, accountId: AccountId): UseCaseResult<List<Playlist>> =
        UseCaseResult.Success(repository.findByAccount(accountId))

    override fun refreshPlaylists(caller: CallerContext, accountId: AccountId): UseCaseResult<List<Playlist>> {
        val (failure, reason) = when (val listing = source.list(accountId)) {
            is PlaylistListing.Listed -> {
                repository.replace(accountId, listing.playlists)
                return UseCaseResult.Success(listing.playlists)
            }
            PlaylistListing.QuotaExceeded -> ErrorCode.YOUTUBE_QUOTA_EXCEEDED to "quota exceeded"
            is PlaylistListing.AuthorizationFailed -> ErrorCode.ACCOUNT_AUTHORIZATION_REQUIRED to listing.reason
            is PlaylistListing.Failed -> ErrorCode.PLAYLISTS_NOT_LOADED to listing.reason
        }
        log.log(System.Logger.Level.WARNING, "Playlist refresh of {0} failed: {1}", accountId.value, reason)
        return UseCaseResult.Failure(UseCaseError(failure))
    }
}
