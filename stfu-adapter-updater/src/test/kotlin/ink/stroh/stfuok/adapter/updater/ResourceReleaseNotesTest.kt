package ink.stroh.stfuok.adapter.updater

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** DEC Q19, J5: the notes of the installed version are an HTML resource per language; none means none are shown. */
class ResourceReleaseNotesTest {
    @Test
    fun theNotesOfTheLanguageAreRead() {
        assertEquals("<h1>Neu in 0.1.0</h1>\n", ResourceReleaseNotes("de", "test-notes/").releaseNotes()?.text)
    }

    @Test
    fun anotherLanguageWithoutNotesGetsTheGermanOnes() {
        // DEC Q243, Q245: English notes, the German ones while there are none.
        assertEquals("<h1>Neu in 0.1.0</h1>\n", ResourceReleaseNotes("en", "test-notes/").releaseNotes()?.text)
    }

    /** J5: the app ships no notes yet; the owner writes them. */
    @Test
    fun theAppHasNoNotesYet() {
        assertNull(ResourceReleaseNotes("de").releaseNotes()?.text)
    }

    /** DEC X5: the notes are read in the language the app has at that moment. */
    @Test
    fun theNotesFollowALanguageSwitch() {
        var language = "en"
        val notes = ResourceReleaseNotes({ language }, "switch-notes/")
        val english = notes.releaseNotes()?.text
        language = "de"

        assertEquals(listOf("<h1>New</h1>\n", "<h1>Neu</h1>\n"), listOf(english, notes.releaseNotes()?.text))
    }
}
