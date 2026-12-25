package ink.stroh.stfuok.playlistservice.control

import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

/** DEC Q320 (a): the stored language, else German on a German system, else English; texts from the own bundle. */
class ControlTextsTest {
    @Test
    fun theStoredLanguageWinsElseTheSystemDecidesBetweenGermanAndEnglish() {
        val chosen = listOf(
            ControlTexts.languageAtStart(null, Locale.GERMANY),
            ControlTexts.languageAtStart(null, Locale.US),
            ControlTexts.languageAtStart(null, Locale.FRANCE),
            ControlTexts.languageAtStart("en", Locale.GERMANY),
            ControlTexts.languageAtStart("de", Locale.US),
        )

        assertEquals(listOf("de", "en", "en", "en", "de"), chosen.map { it.language })
        assertEquals(
            listOf("STFU-OK Playlistservice", "STFU-OK Playlistservice"),
            listOf(Locale.GERMAN, Locale.ENGLISH).map { ControlTexts(it).text("window.title") },
        )
    }
}
