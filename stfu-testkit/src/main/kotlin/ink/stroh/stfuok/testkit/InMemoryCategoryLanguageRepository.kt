package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.VideoCategory
import ink.stroh.stfuok.core.port.outbound.CategoryLanguageRepository

class InMemoryCategoryLanguageRepository : CategoryLanguageRepository {
    private val categories = mutableMapOf<Pair<AccountId, String>, List<VideoCategory>>()

    override fun categories(accountId: AccountId, uiLanguage: String): List<VideoCategory> =
        categories[accountId to uiLanguage].orEmpty()

    override fun replaceCategories(accountId: AccountId, uiLanguage: String, categories: List<VideoCategory>) {
        this.categories[accountId to uiLanguage] = categories.toList()
    }
}
