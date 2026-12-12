package ink.stroh.stfuok.core.port.inbound

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.VideoCategory
import ink.stroh.stfuok.core.domain.VideoLanguage

/** Inbound port for the video categories and languages that templates and videos choose from (ADD 5, DEC Q106). */
interface CategoryLanguagePort {
    /** The cached categories of [accountId] in the app's UI language, in YouTube's order. */
    @RequiresPermission(Permission.READ)
    fun categories(caller: CallerContext, accountId: AccountId): UseCaseResult<List<VideoCategory>>

    /** Loads the categories of the channel's region from YouTube; only a success replaces the cached list. */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun refreshCategories(caller: CallerContext, accountId: AccountId): UseCaseResult<List<VideoCategory>>

    /** The cached languages of [accountId], names in the app's UI language, sorted by name. */
    @RequiresPermission(Permission.READ)
    fun languages(caller: CallerContext, accountId: AccountId): UseCaseResult<List<VideoLanguage>>

    /** Loads the languages from YouTube; only a success replaces the cached list. */
    @RequiresPermission(Permission.CHANGE_CONFIGURATION)
    fun refreshLanguages(caller: CallerContext, accountId: AccountId): UseCaseResult<List<VideoLanguage>>
}
