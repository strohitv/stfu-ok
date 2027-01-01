package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.CategoryLanguageService
import ink.stroh.stfuok.core.domain.VideoCategory
import ink.stroh.stfuok.core.domain.VideoLanguage
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.YouTubeListing
import kotlin.test.Test
import kotlin.test.assertEquals

/** ADD 5, analysis/03 3.2, DEC Q106: the cached categories and languages of each account and their refresh. */
class CategoryLanguageServiceTest {

    private val caller = CallerContext.LOCAL_DESKTOP
    private val source = FakeCategoryLanguageSource()
    private val repository = InMemoryCategoryLanguageRepository()
    private val accounts = InMemoryAccountRepository()
    private val log = RecordingLogger()
    private val service = CategoryLanguageService(source, repository, accounts, "de", log)
    private val categories = listOf(VideoCategory("20", "Gaming"), VideoCategory("1", "Film & Animation"))

    /** DEC Q106: the channel's region, names in the app's UI language. */
    @Test
    fun aRefreshLoadsTheCategoriesOfTheChannelsRegionInTheUiLanguageAndCachesThem() {
        accounts.save(TestAccounts.A.copy(region = "AT"))
        source.categories[TestAccounts.A.id] = categories

        assertEquals(UseCaseResult.Success(categories), service.refreshCategories(caller, TestAccounts.A.id))
        assertEquals(UseCaseResult.Success(categories), service.categories(caller, TestAccounts.A.id))
        assertEquals(listOf("categories account-a AT de"), source.calls)
    }

    /** DEC X5, Q250: each call uses the app's language at that moment; the names stored per language stay. */
    @Test
    fun eachCallUsesTheCurrentLanguage() {
        var language = "de"
        val switching = CategoryLanguageService(source, repository, accounts, { language }, log)
        accounts.save(TestAccounts.A.copy(region = "AT"))
        source.categories[TestAccounts.A.id] = categories
        switching.refreshCategories(caller, TestAccounts.A.id)
        language = "en"

        val english = switching.categories(caller, TestAccounts.A.id)
        switching.refreshCategories(caller, TestAccounts.A.id)
        language = "de"

        assertEquals(UseCaseResult.Success(emptyList()), english)
        assertEquals(UseCaseResult.Success(categories), switching.categories(caller, TestAccounts.A.id))
        assertEquals(listOf("categories account-a AT de", "categories account-a AT en"), source.calls)
    }

    /** DEC Q106: "DE" when the channel's region is unknown (the old app: "de"). */
    @Test
    fun aChannelWithoutRegionGetsTheCategoriesOfGermany() {
        accounts.save(TestAccounts.A)
        service.refreshCategories(caller, TestAccounts.A.id)
        service.refreshCategories(caller, TestAccounts.B.id)

        assertEquals(listOf("categories account-a DE de", "categories account-b DE de"), source.calls)
    }

    /** DEC Q106: every kind of failure has its own code, the cached list stays and the reason is logged. */
    @Test
    fun aFailedCategoryRefreshKeepsTheCachedListAndIsLogged() {
        repository.replaceCategories(TestAccounts.A.id, "de", categories)
        val failures = listOf(YouTubeListing.QuotaExceeded, YouTubeListing.AuthorizationFailed("revoked"), YouTubeListing.Failed("timeout"))

        val codes = failures.map {
            source.failing = it
            (service.refreshCategories(caller, TestAccounts.A.id) as UseCaseResult.Failure).error.code
        }

        assertEquals(listOf(ErrorCode.YOUTUBE_QUOTA_EXCEEDED, ErrorCode.ACCOUNT_AUTHORIZATION_REQUIRED, ErrorCode.CATEGORIES_NOT_LOADED), codes)
        assertEquals(categories, repository.categories(TestAccounts.A.id, "de"))
        assertEquals(
            listOf("quota exceeded", "revoked", "timeout").map { "WARNING Category refresh of account-a failed: $it" },
            log.entries,
        )
    }

    /** DEC Q106, analysis/03 Y14: names in the UI language, sorted by name as people of that language sort them. */
    @Test
    fun aRefreshLoadsTheLanguagesInTheUiLanguageSortedByNameAndCachesThem() {
        source.languages[TestAccounts.A.id] = listOf(language("zu", "Zulu"), language("en", "Englisch"), language("ar-EG", "Ägyptisch-Arabisch"), language("ar", "Arabisch"))
        val sorted = listOf(language("ar-EG", "Ägyptisch-Arabisch"), language("ar", "Arabisch"), language("en", "Englisch"), language("zu", "Zulu"))

        assertEquals(UseCaseResult.Success(sorted), service.refreshLanguages(caller, TestAccounts.A.id))
        assertEquals(UseCaseResult.Success(sorted), service.languages(caller, TestAccounts.A.id))
        assertEquals(listOf("languages account-a de"), source.calls)
    }

    /** DEC Q106: as with the categories, a failure keeps the cached list, has its own code and is logged. */
    @Test
    fun aFailedLanguageRefreshKeepsTheCachedListAndIsLogged() {
        val cached = listOf(language("de", "Deutsch"))
        repository.replaceLanguages(TestAccounts.A.id, "de", cached)
        val failures = listOf(YouTubeListing.QuotaExceeded, YouTubeListing.AuthorizationFailed("revoked"), YouTubeListing.Failed("timeout"))

        val codes = failures.map {
            source.failing = it
            (service.refreshLanguages(caller, TestAccounts.A.id) as UseCaseResult.Failure).error.code
        }

        assertEquals(listOf(ErrorCode.YOUTUBE_QUOTA_EXCEEDED, ErrorCode.ACCOUNT_AUTHORIZATION_REQUIRED, ErrorCode.LANGUAGES_NOT_LOADED), codes)
        assertEquals(cached, repository.languages(TestAccounts.A.id, "de"))
        assertEquals(
            listOf("quota exceeded", "revoked", "timeout").map { "WARNING Language refresh of account-a failed: $it" },
            log.entries,
        )
    }

    private fun language(id: String, name: String) = VideoLanguage(id, id, name)
}
