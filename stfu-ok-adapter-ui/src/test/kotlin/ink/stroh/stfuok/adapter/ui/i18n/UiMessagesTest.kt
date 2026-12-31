package ink.stroh.stfuok.adapter.ui.i18n

import ink.stroh.stfuok.core.port.inbound.Message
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

    @Test
    fun aMessageOfTheCoreIsTranslatedWithItsParameters() {
        assertEquals("a.mp4 wurde nach Archiv verschoben.", messages("de").text(Message("moved", listOf("a.mp4", "Archiv"))))
    }

    /** DEC X5, Q246: a switch changes the texts read afterwards and tells the listeners once; the same language does nothing. */
    @Test
    fun switchingTheLanguageChangesLaterTextsAndTellsTheListeners() {
        val messages = messages("de")
        val heard = mutableListOf<String>()
        messages.onSwitch { heard += it.language }

        messages.switchTo(UiLanguage("en"))
        messages.switchTo(UiLanguage("en"))

        assertEquals("There are 1,234.5 files in Videos.", messages.text("files", 1234.5, "Videos"))
        assertEquals(listOf("en"), heard)
    }
}
