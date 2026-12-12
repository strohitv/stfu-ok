package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.VideoCategory
import ink.stroh.stfuok.core.domain.VideoLanguage
import ink.stroh.stfuok.core.port.outbound.CategoryLanguageSourcePort
import ink.stroh.stfuok.core.port.outbound.YouTubeListing
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

/**
 * What every CategoryLanguageSourcePort does (analysis/03 Y13, Y14, DEC Q106): the assignable categories of a region
 * and the languages, names in the asked language, in YouTube's order (the core sorts the languages).
 */
abstract class CategoryLanguageSourceContract {
    protected abstract val source: CategoryLanguageSourcePort

    /** For [account], YouTube offers the assignable [categories] of [region], titles in [hl], in this order. */
    protected abstract fun offersCategories(account: AccountId, region: String, hl: String, categories: List<VideoCategory>)

    /** For [account], YouTube offers [languages], names in [hl], in this order. */
    protected abstract fun offersLanguages(account: AccountId, hl: String, languages: List<VideoLanguage>)

    private val account = AccountId("UC-contract")

    @Test
    fun theCategoriesOfTheRegionAreListedInYouTubesOrder() {
        val categories = listOf(VideoCategory("20", "Gaming"), VideoCategory("1", "Film & Animation"), VideoCategory("10", "Musik"))
        offersCategories(account, "AT", "de", categories)

        assertEquals(YouTubeListing.Listed(categories), source.categories(account, "AT", "de"))
    }

    @Test
    fun theLanguagesAreListedInYouTubesOrder() {
        val languages = listOf(VideoLanguage("zu", "zu", "Zulu"), VideoLanguage("de", "de", "Deutsch"), VideoLanguage("en-GB", "en-GB", "Englisch (Vereinigtes Königreich)"))
        offersLanguages(account, "de", languages)

        assertEquals(YouTubeListing.Listed(languages), source.languages(account, "de"))
    }

    @Test
    fun nothingOfferedGivesEmptyLists() {
        offersCategories(account, "DE", "de", emptyList())
        offersLanguages(account, "de", emptyList())

        assertEquals(YouTubeListing.Listed(emptyList()), source.categories(account, "DE", "de"))
        assertEquals(YouTubeListing.Listed(emptyList()), source.languages(account, "de"))
    }
}
