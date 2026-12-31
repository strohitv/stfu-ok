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
 * DEC Q106); names come in the app's UI language at the moment of the call (DEC X5), stored per language.
 */
class CategoryLanguageService(
    private val source: CategoryLanguageSourcePort,
    private val repository: CategoryLanguageRepository,
    private val accounts: AccountRepository,
    private val currentLanguage: () -> String,
    private val log: System.Logger = System.getLogger(CategoryLanguageService::class.java.name),
) : CategoryLanguagePort {
    constructor(
        source: CategoryLanguageSourcePort,
        repository: CategoryLanguageRepository,
        accounts: AccountRepository,
        uiLanguage: String,
        log: System.Logger = System.getLogger(CategoryLanguageService::class.java.name),
    ) : this(source, repository, accounts, { uiLanguage }, log)

    override fun categories(caller: CallerContext, accountId: AccountId): UseCaseResult<List<VideoCategory>> =
        UseCaseResult.Success(repository.categories(accountId, currentLanguage()))

    override fun refreshCategories(caller: CallerContext, accountId: AccountId): UseCaseResult<List<VideoCategory>> {
        val uiLanguage = currentLanguage()
        val region = accounts.find(accountId)?.region ?: UNKNOWN_REGION
        return refresh("Category", accountId, source.categories(accountId, region, uiLanguage), ErrorCode.CATEGORIES_NOT_LOADED) {
            repository.replaceCategories(accountId, uiLanguage, it)
            it
        }
    }

    override fun languages(caller: CallerContext, accountId: AccountId): UseCaseResult<List<VideoLanguage>> =
        UseCaseResult.Success(repository.languages(accountId, currentLanguage()))

    /** analysis/03 Y14: sorted by name as the UI language sorts (the old app: the UI culture's order). */
    override fun refreshLanguages(caller: CallerContext, accountId: AccountId): UseCaseResult<List<VideoLanguage>> {
        val uiLanguage = currentLanguage()
        return refresh("Language", accountId, source.languages(accountId, uiLanguage), ErrorCode.LANGUAGES_NOT_LOADED) { listed ->
            val collator = Collator.getInstance(Locale.forLanguageTag(uiLanguage))
            listed.sortedWith(compareBy(collator) { it.name }).also { repository.replaceLanguages(accountId, uiLanguage, it) }
        }
    }

    /** DEC Q106: only a listing replaces the cache ([store] gives what was cached); a failure keeps it, is logged and has its code. */
    private fun <T> refresh(
        kind: String,
        accountId: AccountId,
        listing: YouTubeListing<T>,
        notLoaded: ErrorCode,
        store: (List<T>) -> List<T>,
    ): UseCaseResult<List<T>> {
        val (failure, reason) = when (listing) {
            is YouTubeListing.Listed -> return UseCaseResult.Success(store(listing.items))
            YouTubeListing.QuotaExceeded -> ErrorCode.YOUTUBE_QUOTA_EXCEEDED to "quota exceeded"
            is YouTubeListing.AuthorizationFailed -> ErrorCode.ACCOUNT_AUTHORIZATION_REQUIRED to listing.reason
            is YouTubeListing.Failed -> notLoaded to listing.reason
        }
        log.log(System.Logger.Level.WARNING, "{0} refresh of {1} failed: {2}", kind, accountId.value, reason)
        return UseCaseResult.Failure(UseCaseError(failure))
    }

    private companion object {
        /** DEC Q106: the region when the channel has none. */
        const val UNKNOWN_REGION = "DE"
    }
}
