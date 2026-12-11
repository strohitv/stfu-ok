package ink.stroh.stfuok.adapter.youtube

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.Playlist
import ink.stroh.stfuok.core.port.outbound.PlaylistListing
import ink.stroh.stfuok.core.port.outbound.PlaylistSourcePort
import java.time.Instant

/** The channel's own playlists on YouTube (analysis/03 Y12, DEC Q50): all pages of playlists.list with mine=true. */
class GooglePlaylistSource(private val google: GoogleAuthorization) : PlaylistSourcePort {

    override fun list(accountId: AccountId): PlaylistListing {
        val call = google.withYouTube(accountId) { youTube ->
            buildList {
                var page: String? = null
                do {
                    val answer = youTube.playlists().list(SNIPPET).setMine(true).setMaxResults(PAGE_SIZE).setPageToken(page).execute()
                    answer.items.orEmpty().mapTo(this) { found ->
                        Playlist(found.id, found.snippet?.title.orEmpty(), found.snippet?.publishedAt?.let { Instant.ofEpochMilli(it.value) })
                    }
                    page = answer.nextPageToken
                } while (page != null)
            }
        }
        return when (call) {
            is GoogleCall.Done -> PlaylistListing.Listed(call.value)
            is GoogleCall.AuthorizationRequired -> PlaylistListing.AuthorizationFailed(call.reason)
            is GoogleCall.Temporary -> PlaylistListing.Failed(call.reason)
        }
    }

    private companion object {
        val SNIPPET = listOf("snippet")

        /** analysis/03 Y12: the most YouTube gives per page. */
        const val PAGE_SIZE = 50L
    }
}
