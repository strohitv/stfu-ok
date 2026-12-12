package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.VideoCategory
import ink.stroh.stfuok.core.domain.VideoLanguage

/**
 * Outbound port: the video categories and languages YouTube offers (analysis/03 Y13, Y14, DEC Q106).
 * Its contract test comes with the YouTube adapter.
 */
interface CategoryLanguageSourcePort {
    /** The assignable categories of [regionCode], titles in the language [hl], in YouTube's order. */
    fun categories(accountId: AccountId, regionCode: String, hl: String): YouTubeListing<VideoCategory>

    /** The languages YouTube offers, names in the language [hl]. */
    fun languages(accountId: AccountId, hl: String): YouTubeListing<VideoLanguage>
}

/** The answer of a YouTube list call. */
sealed interface YouTubeListing<out T> {
    data class Listed<T>(val items: List<T>) : YouTubeListing<T>

    data object QuotaExceeded : YouTubeListing<Nothing>

    data class AuthorizationFailed(val reason: String) : YouTubeListing<Nothing>

    /** Any other failure; [reason] is for the log. */
    data class Failed(val reason: String) : YouTubeListing<Nothing>
}
