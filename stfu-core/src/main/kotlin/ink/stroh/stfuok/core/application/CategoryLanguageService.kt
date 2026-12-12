package ink.stroh.stfuok.core.application

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.VideoCategory
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CategoryLanguagePort
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.AccountRepository
import ink.stroh.stfuok.core.port.outbound.CategoryLanguageRepository
import ink.stroh.stfuok.core.port.outbound.CategoryLanguageSourcePort
import ink.stroh.stfuok.core.port.outbound.YouTubeListing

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
        val listing = source.categories(accountId, region, uiLanguage) as YouTubeListing.Listed
        repository.replaceCategories(accountId, uiLanguage, listing.items)
        return UseCaseResult.Success(listing.items)
    }

    private companion object {
        /** DEC Q106: the region when the channel has none. */
        const val UNKNOWN_REGION = "DE"
    }
}
