package ink.stroh.stfuok.adapter.youtube

import com.google.api.client.googleapis.json.GoogleJsonResponseException
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.VideoCategory
import ink.stroh.stfuok.core.domain.VideoLanguage
import ink.stroh.stfuok.core.port.outbound.CategoryLanguageSourcePort
import ink.stroh.stfuok.core.port.outbound.YouTubeListing

/**
 * The video categories of a region and the languages YouTube offers (analysis/03 Y13, Y14, DEC Q106), with the
 * account's token (the old app sent the languages call with an API key only).
 */
class GoogleCategoryLanguageSource(private val google: GoogleAuthorization) : CategoryLanguageSourcePort {

    override fun categories(accountId: AccountId, regionCode: String, hl: String): YouTubeListing<VideoCategory> =
        listingOf {
            google.withYouTube(accountId) { youTube ->
                youTube.videoCategories().list(SNIPPET).setRegionCode(regionCode).setHl(hl).execute()
                    .items.orEmpty()
                    .filter { it.snippet?.assignable == true }
                    .map { VideoCategory(it.id, it.snippet?.title.orEmpty()) }
            }
        }

    override fun languages(accountId: AccountId, hl: String): YouTubeListing<VideoLanguage> =
        listingOf {
            google.withYouTube(accountId) { youTube ->
                youTube.i18nLanguages().list(SNIPPET).setHl(hl).execute()
                    .items.orEmpty()
                    .map { VideoLanguage(it.id, it.snippet?.hl.orEmpty(), it.snippet?.name.orEmpty()) }
            }
        }

    private fun <T> listingOf(list: () -> GoogleCall<List<T>>): YouTubeListing<T> {
        val call = try {
            list()
        } catch (e: GoogleJsonResponseException) {
            return failureOf(e)
        }
        return when (call) {
            is GoogleCall.Done -> YouTubeListing.Listed(call.value)
            is GoogleCall.AuthorizationRequired -> YouTubeListing.AuthorizationFailed(call.reason)
            is GoogleCall.Temporary -> YouTubeListing.Failed(call.reason)
        }
    }

    /** analysis/03 1.4: quota waits, a refused token needs a new sign-in; any other answer fails with status, reason and YouTube's message. */
    private fun failureOf(e: GoogleJsonResponseException): YouTubeListing<Nothing> {
        val reason = e.details?.errors?.firstOrNull()?.reason
        val text = "${e.statusCode} $reason: ${e.details?.message}"
        return when {
            e.statusCode == 403 && reason in QUOTA_REASONS -> YouTubeListing.QuotaExceeded
            e.statusCode == 401 -> YouTubeListing.AuthorizationFailed(text)
            else -> YouTubeListing.Failed(text)
        }
    }

    private companion object {
        val SNIPPET = listOf("snippet")

        val QUOTA_REASONS = setOf("quotaExceeded", "dailyLimitExceeded")
    }
}
