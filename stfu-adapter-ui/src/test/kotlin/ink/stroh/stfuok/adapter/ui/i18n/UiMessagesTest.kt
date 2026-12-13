package ink.stroh.stfuok.adapter.ui.i18n

import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

/** The UI's message source (spec/12): one bundle, German base, the language's own file when it has one. */
class UiMessagesTest {
    private fun messages(tag: String) = UiMessages.load(UiLanguage(tag), "i18n/sample")

    @Test
    fun aLanguageWithItsOwnFileGetsItsTexts() {
        assertEquals("Hello", messages("en").text("greeting"))
    }

    @Test
    fun aLanguageWithoutItsOwnFileGetsTheGermanBaseEvenWhenTheJvmDefaultHasAFile() {
        val before = Locale.getDefault()
        Locale.setDefault(Locale.ENGLISH)
        try {
            assertEquals("Hallo", messages("fr").text("greeting"))
        } finally {
            Locale.setDefault(before)
        }
    }

    @Test
    fun placeholdersAreFormattedForTheLanguage() {
        assertEquals("Es sind 1.234,5 Dateien in Videos.", messages("de").text("files", 1234.5, "Videos"))
    }
}
