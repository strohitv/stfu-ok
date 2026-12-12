package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.VideoCategory
import ink.stroh.stfuok.core.domain.VideoLanguage
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CategoryLanguagePort
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.AccountRepository
import ink.stroh.stfuok.core.port.outbound.CategoryLanguageRepository
import ink.stroh.stfuok.core.port.outbound.CategoryLanguageSourcePort
import ink.stroh.stfuok.core.port.outbound.YouTubeListing
import java.text.Collator
import java.util.Locale

/**
 * The cached video categories and languages of each account and their refresh from YouTube (ADD 5, analysis/03 3.2,
 * DEC Q106); names come in [uiLanguage], the app's UI language.
 */
class CategoryLanguageService(
    private val source: CategoryLanguageSourcePort,
    private val repository: CategoryLanguageRepository,
    private val accounts: AccountRepository,
    private val uiLanguage: String,
    private val log: System.Logger = System.getLogger(CategoryLanguageService::class.java.name),
) : CategoryLanguagePort {
    override fun categories(caller: CallerContext, accountId: AccountId): UseCaseResult<List<VideoCategory>> =
        UseCaseResult.Success(repository.categories(accountId, uiLanguage))

    override fun refreshCategories(caller: CallerContext, accountId: AccountId): UseCaseResult<List<VideoCategory>> {
        val region = accounts.find(accountId)?.region ?: UNKNOWN_REGION
        val (failure, reason) = when (val listing = source.categories(accountId, region, uiLanguage)) {
            is YouTubeListing.Listed -> {
                repository.replaceCategories(accountId, uiLanguage, listing.items)
                return UseCaseResult.Success(listing.items)
            }
            YouTubeListing.QuotaExceeded -> ErrorCode.YOUTUBE_QUOTA_EXCEEDED to "quota exceeded"
            is YouTubeListing.AuthorizationFailed -> ErrorCode.ACCOUNT_AUTHORIZATION_REQUIRED to listing.reason
            is YouTubeListing.Failed -> ErrorCode.CATEGORIES_NOT_LOADED to listing.reason
        }
        log.log(System.Logger.Level.WARNING, "Category refresh of {0} failed: {1}", accountId.value, reason)
        return UseCaseResult.Failure(UseCaseError(failure))
    }

    override fun languages(caller: CallerContext, accountId: AccountId): UseCaseResult<List<VideoLanguage>> =
        UseCaseResult.Success(repository.languages(accountId, uiLanguage))

    /** analysis/03 Y14: sorted by name as the UI language sorts (the old app: the UI culture's order). */
    override fun refreshLanguages(caller: CallerContext, accountId: AccountId): UseCaseResult<List<VideoLanguage>> {
        val listing = source.languages(accountId, uiLanguage) as YouTubeListing.Listed
        val collator = Collator.getInstance(Locale.forLanguageTag(uiLanguage))
        val sorted = listing.items.sortedWith(compareBy(collator) { it.name })
        repository.replaceLanguages(accountId, uiLanguage, sorted)
        return UseCaseResult.Success(sorted)
    }

    private companion object {
        /** DEC Q106: the region when the channel has none. */
        const val UNKNOWN_REGION = "DE"
    }
}
