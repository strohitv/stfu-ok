package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.PlaylistService
import ink.stroh.stfuok.core.domain.Playlist
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

/** ADD 6, analysis/03 3.1, DEC Q50: the cached playlists of each account and their refresh. */
class PlaylistServiceTest {

    private val caller = CallerContext.LOCAL_DESKTOP
    private val source = FakePlaylistSource()
    private val repository = InMemoryPlaylistRepository()
    private val service = PlaylistService(source, repository)
    private val listed = listOf(playlist("PL-1", "Let's Play"), playlist("PL-2", "Shorts"))

    @Test
    fun aRefreshLoadsThePlaylistsOfTheAccountAndCachesThem() {
        source.playlists[TestAccounts.A.id] = listed

        assertEquals(UseCaseResult.Success(listed), service.refreshPlaylists(caller, TestAccounts.A.id))
        assertEquals(UseCaseResult.Success(listed), service.playlists(caller, TestAccounts.A.id))
    }

    private fun playlist(id: String, title: String) = Playlist(id, title, Instant.parse("2026-01-02T03:04:05Z"))
}
