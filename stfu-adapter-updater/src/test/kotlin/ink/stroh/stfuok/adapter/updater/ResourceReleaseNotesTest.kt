package ink.stroh.stfuok.adapter.updater

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** DEC Q19, J5: the notes of the installed version are a Markdown resource per language (AC7 test 4); none means none are shown. */
class ResourceReleaseNotesTest {
    @Test
    fun theNotesOfTheLanguageAreRead() {
        assertEquals("# Neu in 0.1.0\n", ResourceReleaseNotes("de", "test-notes/").releaseNotes()?.text)
    }

    @Test
    fun anotherLanguageWithoutNotesGetsTheGermanOnes() {
        // DEC Q243, Q245: English notes, the German ones while there are none.
        assertEquals("# Neu in 0.1.0\n", ResourceReleaseNotes("en", "test-notes/").releaseNotes()?.text)
    }

    /** AC7 test 5 (P3): the page is the read file on GitHub at the version's tag; an English UI without English notes gets the German page. */
    @Test
    fun thePageIsTheReadFileAtTheVersionsTag() {
        val notes = ResourceReleaseNotes("en", "test-notes/", InstalledNotesPages("owner/repo", "1.2.0", "module/test-notes/"))

        assertEquals("https://github.com/owner/repo/blob/v1.2.0/module/test-notes/release-notes-de.md", notes.releaseNotes()?.page)
    }

    /** AC7 test 6 (P3): a build that is no release (every build before one, the mock too) links to the file on main. */
    @Test
    fun aSnapshotLinksToTheFileOnMain() {
        val notes = ResourceReleaseNotes("de", "test-notes/", InstalledNotesPages("owner/repo", "1.3.0-SNAPSHOT", "module/test-notes/"))

        assertEquals("https://github.com/owner/repo/blob/main/module/test-notes/release-notes-de.md", notes.releaseNotes()?.page)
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

        assertEquals(listOf("# New\n", "# Neu\n"), listOf(english, notes.releaseNotes()?.text))
    }
}
