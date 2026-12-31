package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.VideoCategory
import ink.stroh.stfuok.core.domain.VideoLanguage
import ink.stroh.stfuok.core.port.outbound.CategoryLanguageRepository
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

/** Contract every [CategoryLanguageRepository] implementation must fulfil (the fake and the real adapters); DEC Q106. */
abstract class CategoryLanguageRepositoryContract {

    protected abstract fun createRepository(): CategoryLanguageRepository

    private val accountA = TestAccounts.A.id
    private val accountB = TestAccounts.B.id

    @Test
    fun storedCategoriesAreReturnedForTheirAccountAndUiLanguageOnlyInTheirOrder() {
        val repository = createRepository()
        val categories = listOf(VideoCategory("20", "Gaming"), VideoCategory("1", "Film & Animation"))
        repository.replaceCategories(accountA, "de", categories)
        repository.replaceCategories(accountA, "en", listOf(VideoCategory("20", "Gaming (en)")))
        repository.replaceCategories(accountB, "de", listOf(VideoCategory("10", "Musik")))

        assertEquals(categories, repository.categories(accountA, "de"))
    }

    @Test
    fun storedLanguagesAreReturnedForTheirAccountAndUiLanguageOnlyInTheirOrder() {
        val repository = createRepository()
        val languages = listOf(VideoLanguage("zu", "zu", "Zulu"), VideoLanguage("de", "de", "Deutsch"))
        repository.replaceLanguages(accountA, "de", languages)
        repository.replaceLanguages(accountA, "en", listOf(VideoLanguage("de", "de", "German")))
        repository.replaceLanguages(accountB, "de", listOf(VideoLanguage("en", "en", "Englisch")))

        assertEquals(languages, repository.languages(accountA, "de"))
    }

    @Test
    fun anAccountWithoutARefreshHasNoCategoriesAndNoLanguages() {
        val repository = createRepository()

        assertEquals(emptyList(), repository.categories(accountA, "de"))
        assertEquals(emptyList(), repository.languages(accountA, "de"))
    }

    @Test
    fun replacingTheCategoriesDropsTheWholeOldListAndLeavesTheLanguages() {
        val repository = createRepository()
        val languages = listOf(VideoLanguage("fr", "fr", "Französisch"), VideoLanguage("de", "de", "Deutsch"))
        repository.replaceCategories(accountA, "de", listOf(VideoCategory("1", "Old"), VideoCategory("20", "Gaming")))
        repository.replaceLanguages(accountA, "de", languages)

        repository.replaceCategories(accountA, "de", listOf(VideoCategory("20", "Gaming, renamed")))

        assertEquals(listOf(VideoCategory("20", "Gaming, renamed")), repository.categories(accountA, "de"))
        assertEquals(languages, repository.languages(accountA, "de"))
    }

    @Test
    fun replacingTheLanguagesDropsTheWholeOldListAndLeavesTheCategories() {
        val repository = createRepository()
        val categories = listOf(VideoCategory("1", "Film & Animation"), VideoCategory("20", "Gaming"))
        repository.replaceCategories(accountA, "de", categories)
        repository.replaceLanguages(accountA, "de", listOf(VideoLanguage("fr", "fr", "Alt"), VideoLanguage("de", "de", "Deutsch")))

        repository.replaceLanguages(accountA, "de", listOf(VideoLanguage("de", "de", "Deutsch, renamed")))

        assertEquals(listOf(VideoLanguage("de", "de", "Deutsch, renamed")), repository.languages(accountA, "de"))
        assertEquals(categories, repository.categories(accountA, "de"))
    }
}
