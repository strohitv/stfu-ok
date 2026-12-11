package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.Playlist
import ink.stroh.stfuok.core.port.outbound.PlaylistListing
import ink.stroh.stfuok.core.port.outbound.PlaylistSourcePort
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertEquals

/** What every PlaylistSourcePort does (analysis/03 Y12, DEC Q50): all of a channel's own playlists, in YouTube's order. */
abstract class PlaylistSourceContract {
    protected abstract val source: PlaylistSourcePort

    /** The channel of [account] has [playlists], in this order. */
    protected abstract fun channelHas(account: AccountId, playlists: List<Playlist>)

    private val account = AccountId("UC-contract")

    @Test
    fun everyPlaylistOfTheChannelIsListedInYouTubesOrder() {
        val playlists = listOf(
            Playlist("PL-b", "Zweite Staffel", Instant.parse("2026-02-01T10:00:00Z")),
            Playlist("PL-a", "Erste Staffel", Instant.parse("2025-01-01T10:00:00Z")),
            Playlist("PL-c", "Ohne Datum", null),
        )
        channelHas(account, playlists)

        assertEquals(PlaylistListing.Listed(playlists), source.list(account))
    }

    @Test
    fun aChannelWithoutPlaylistsGivesAnEmptyList() {
        channelHas(account, emptyList())

        assertEquals(PlaylistListing.Listed(emptyList()), source.list(account))
    }
}
