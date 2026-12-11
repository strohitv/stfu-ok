package ink.stroh.stfuok.adapter.youtube

import com.google.api.client.googleapis.json.GoogleJsonResponseException
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.Playlist
import ink.stroh.stfuok.core.port.outbound.PlaylistListing
import ink.stroh.stfuok.core.port.outbound.PlaylistSourcePort
import java.time.Instant

/** The channel's own playlists on YouTube (analysis/03 Y12, DEC Q50): all pages of playlists.list with mine=true. */
class GooglePlaylistSource(private val google: GoogleAuthorization) : PlaylistSourcePort {

    override fun list(accountId: AccountId): PlaylistListing {
        val call = try {
            pages(accountId)
        } catch (e: GoogleJsonResponseException) {
            return failureOf(e)
        }
        return when (call) {
            is GoogleCall.Done -> PlaylistListing.Listed(call.value)
            is GoogleCall.AuthorizationRequired -> PlaylistListing.AuthorizationFailed(call.reason)
            is GoogleCall.Temporary -> PlaylistListing.Failed(call.reason)
        }
    }

    private fun pages(accountId: AccountId): GoogleCall<List<Playlist>> =
        google.withYouTube(accountId) { youTube ->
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

    /** analysis/03 1.4: quota waits, a refused token needs a new sign-in; any other answer fails with status, reason and YouTube's message. */
    private fun failureOf(e: GoogleJsonResponseException): PlaylistListing {
        val reason = e.details?.errors?.firstOrNull()?.reason
        val text = "${e.statusCode} $reason: ${e.details?.message}"
        return when {
            e.statusCode == 403 && reason in QUOTA_REASONS -> PlaylistListing.QuotaExceeded
            e.statusCode == 401 -> PlaylistListing.AuthorizationFailed(text)
            else -> PlaylistListing.Failed(text)
        }
    }

    private companion object {
        val SNIPPET = listOf("snippet")

        /** analysis/03 Y12: the most YouTube gives per page. */
        const val PAGE_SIZE = 50L

        val QUOTA_REASONS = setOf("quotaExceeded", "dailyLimitExceeded")
    }
}
