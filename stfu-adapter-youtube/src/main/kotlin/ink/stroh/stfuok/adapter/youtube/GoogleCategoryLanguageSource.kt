package ink.stroh.stfuok.adapter.youtube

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
        listingOf(
            google.withYouTube(accountId) { youTube ->
                youTube.videoCategories().list(SNIPPET).setRegionCode(regionCode).setHl(hl).execute()
                    .items.orEmpty()
                    .filter { it.snippet?.assignable == true }
                    .map { VideoCategory(it.id, it.snippet?.title.orEmpty()) }
            },
        )

    override fun languages(accountId: AccountId, hl: String): YouTubeListing<VideoLanguage> =
        listingOf(
            google.withYouTube(accountId) { youTube ->
                youTube.i18nLanguages().list(SNIPPET).setHl(hl).execute()
                    .items.orEmpty()
                    .map { VideoLanguage(it.id, it.snippet?.hl.orEmpty(), it.snippet?.name.orEmpty()) }
            },
        )

    private fun <T> listingOf(call: GoogleCall<List<T>>): YouTubeListing<T> = when (call) {
        is GoogleCall.Done -> YouTubeListing.Listed(call.value)
        is GoogleCall.AuthorizationRequired -> YouTubeListing.AuthorizationFailed(call.reason)
        is GoogleCall.Temporary -> YouTubeListing.Failed(call.reason)
    }

    private companion object {
        val SNIPPET = listOf("snippet")
    }
}
