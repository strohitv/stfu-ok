package ink.stroh.stfuok.adapter.ui.i18n

import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC X3: German and English load as chosen, whatever the default language of the machine. */
class UiLanguagesTest {
    @Test
    fun eachLanguageLoadsItsOwnTexts() {
        val before = Locale.getDefault()
        try {
            val texts = listOf(Locale.ENGLISH, Locale.GERMAN).flatMap { default ->
                Locale.setDefault(default)
                listOf("de", "en").map { UiMessages.load(UiLanguage(it), UiMessages.BASE_NAME).text("menu.file.quit") }
            }

            assertEquals(listOf("Beenden", "Quit", "Beenden", "Quit"), texts)
        } finally {
            Locale.setDefault(before)
        }
    }
}
