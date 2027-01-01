package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.PlaylistService
import ink.stroh.stfuok.core.domain.Playlist
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.PlaylistListing
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

/** ADD 6, analysis/03 3.1, DEC Q50: the cached playlists of each account and their refresh. */
class PlaylistServiceTest {

    private val caller = CallerContext.LOCAL_DESKTOP
    private val source = FakePlaylistSource()
    private val repository = InMemoryPlaylistRepository()
    private val log = RecordingLogger()
    private val service = PlaylistService(source, repository, log)
    private val listed = listOf(playlist("PL-1", "Let's Play"), playlist("PL-2", "Shorts"))

    @Test
    fun aRefreshLoadsThePlaylistsOfTheAccountAndCachesThem() {
        source.playlists[TestAccounts.A.id] = listed

        assertEquals(UseCaseResult.Success(listed), service.refreshPlaylists(caller, TestAccounts.A.id))
        assertEquals(UseCaseResult.Success(listed), service.playlists(caller, TestAccounts.A.id))
    }

    /** DEC Q50: a failed refresh keeps the cached list (the old app did not catch the error). */
    @Test
    fun aRefreshBeyondTheQuotaKeepsTheCachedList() {
        repository.replace(TestAccounts.A.id, listed)
        source.failing = PlaylistListing.QuotaExceeded

        assertEquals(ErrorCode.YOUTUBE_QUOTA_EXCEEDED, (service.refreshPlaylists(caller, TestAccounts.A.id) as UseCaseResult.Failure).error.code)
        assertEquals(listed, repository.findByAccount(TestAccounts.A.id))
    }

    /** DEC Q50: every kind of failure has its own code, and the cached list stays. */
    @Test
    fun otherFailedRefreshesKeepTheCachedListToo() {
        repository.replace(TestAccounts.A.id, listed)
        val codes = listOf(PlaylistListing.AuthorizationFailed("revoked"), PlaylistListing.Failed("timeout")).map {
            source.failing = it
            (service.refreshPlaylists(caller, TestAccounts.A.id) as UseCaseResult.Failure).error.code
        }

        assertEquals(listOf(ErrorCode.ACCOUNT_AUTHORIZATION_REQUIRED, ErrorCode.PLAYLISTS_NOT_LOADED), codes)
        assertEquals(listed, repository.findByAccount(TestAccounts.A.id))
    }

    @Test
    fun theReasonOfAFailedRefreshIsLogged() {
        source.failing = PlaylistListing.Failed("timeout")

        service.refreshPlaylists(caller, TestAccounts.A.id)

        assertEquals(listOf("WARNING Playlist refresh of account-a failed: timeout"), log.entries)
    }

    @Test
    fun aRefreshBeyondTheQuotaOrWithoutAuthorizationIsLoggedToo() {
        listOf(PlaylistListing.QuotaExceeded, PlaylistListing.AuthorizationFailed("revoked")).forEach {
            source.failing = it
            service.refreshPlaylists(caller, TestAccounts.A.id)
        }

        assertEquals(
            listOf("WARNING Playlist refresh of account-a failed: quota exceeded", "WARNING Playlist refresh of account-a failed: revoked"),
            log.entries,
        )
    }

    private fun playlist(id: String, title: String) = Playlist(id, title, Instant.parse("2026-01-02T03:04:05Z"))
}
