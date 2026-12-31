package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.VideoCategory
import ink.stroh.stfuok.core.domain.VideoLanguage

class FakeCategoryLanguageSourceContractTest : CategoryLanguageSourceContract() {
    override val source = FakeCategoryLanguageSource()

    override fun offersCategories(account: AccountId, region: String, hl: String, categories: List<VideoCategory>) {
        source.categories[account] = categories
    }

    override fun offersLanguages(account: AccountId, hl: String, languages: List<VideoLanguage>) {
        source.languages[account] = languages
    }
}
