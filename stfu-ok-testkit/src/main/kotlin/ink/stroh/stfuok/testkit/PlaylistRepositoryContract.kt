package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.Playlist
import ink.stroh.stfuok.core.port.outbound.PlaylistRepository
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals

/** Contract every [PlaylistRepository] implementation must fulfil (the fake and the real adapters). */
abstract class PlaylistRepositoryContract {

    protected abstract fun createRepository(): PlaylistRepository

    private val accountA = TestAccounts.A.id
    private val accountB = TestAccounts.B.id

    @Test
    fun storedPlaylistsAreReturnedForTheirAccountOnlyInTheirOrder() {
        val repository = createRepository()
        val playlists = listOf(playlist("PL-z", "Zelda"), playlist("PL-a", "Anno"))
        repository.replace(accountA, playlists)
        repository.replace(accountB, listOf(playlist("PL-b", "Other")))

        assertEquals(playlists, repository.findByAccount(accountA))
    }

    @Test
    fun anAccountWithoutARefreshHasNoPlaylists() {
        assertEquals(emptyList(), createRepository().findByAccount(accountA))
    }

    @Test
    fun replacingDropsTheWholeOldList() {
        val repository = createRepository()
        repository.replace(accountA, listOf(playlist("PL-old", "Old"), playlist("PL-kept", "Kept")))

        repository.replace(accountA, listOf(playlist("PL-kept", "Kept, renamed")))

        assertEquals(listOf(playlist("PL-kept", "Kept, renamed")), repository.findByAccount(accountA))
    }

    private fun playlist(id: String, title: String) = Playlist(id, title, Instant.parse("2026-01-02T03:04:05Z"))
}
