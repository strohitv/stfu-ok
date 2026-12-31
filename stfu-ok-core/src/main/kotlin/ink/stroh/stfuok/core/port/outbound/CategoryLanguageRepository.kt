package ink.stroh.stfuok.core.port.outbound

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.VideoCategory
import ink.stroh.stfuok.core.domain.VideoLanguage

/** Outbound port: the cached categories and languages of each account per UI language (DEC Q106); account-scoped. */
interface CategoryLanguageRepository {
    /** The cached categories of [accountId] in [uiLanguage], in the stored order; empty before the first refresh. */
    fun categories(accountId: AccountId, uiLanguage: String): List<VideoCategory>

    /** Replaces the whole cached category list of [accountId] in [uiLanguage]. */
    fun replaceCategories(accountId: AccountId, uiLanguage: String, categories: List<VideoCategory>)

    /** The cached languages of [accountId] in [uiLanguage], in the stored order; empty before the first refresh. */
    fun languages(accountId: AccountId, uiLanguage: String): List<VideoLanguage>

    /** Replaces the whole cached language list of [accountId] in [uiLanguage]. */
    fun replaceLanguages(accountId: AccountId, uiLanguage: String, languages: List<VideoLanguage>)
}
