package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.application.CategoryLanguageService
import ink.stroh.stfuok.core.domain.VideoCategory
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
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

    /** DEC Q106: "DE" when the channel's region is unknown (the old app: "de"). */
    @Test
    fun aChannelWithoutRegionGetsTheCategoriesOfGermany() {
        accounts.save(TestAccounts.A)
        service.refreshCategories(caller, TestAccounts.A.id)
        service.refreshCategories(caller, TestAccounts.B.id)

        assertEquals(listOf("categories account-a DE de", "categories account-b DE de"), source.calls)
    }
}
