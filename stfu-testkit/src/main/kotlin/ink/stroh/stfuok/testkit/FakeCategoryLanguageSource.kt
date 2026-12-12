package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.VideoCategory
import ink.stroh.stfuok.core.domain.VideoLanguage
import ink.stroh.stfuok.core.port.outbound.CategoryLanguageSourcePort
import ink.stroh.stfuok.core.port.outbound.YouTubeListing

/** Lists the categories set per account; [failing] makes every listing return it instead. */
class FakeCategoryLanguageSource : CategoryLanguageSourcePort {
    val categories = mutableMapOf<AccountId, List<VideoCategory>>()
    val languages = mutableMapOf<AccountId, List<VideoLanguage>>()
    var failing: YouTubeListing<Nothing>? = null

    /** The calls so far, in order: "categories <account> <region> <hl>" or "languages <account> <hl>". */
    val calls = mutableListOf<String>()

    override fun categories(accountId: AccountId, regionCode: String, hl: String): YouTubeListing<VideoCategory> {
        calls += "categories ${accountId.value} $regionCode $hl"
        return failing ?: YouTubeListing.Listed(categories[accountId].orEmpty())
    }

    override fun languages(accountId: AccountId, hl: String): YouTubeListing<VideoLanguage> {
        calls += "languages ${accountId.value} $hl"
        return failing ?: YouTubeListing.Listed(languages[accountId].orEmpty())
    }
}
