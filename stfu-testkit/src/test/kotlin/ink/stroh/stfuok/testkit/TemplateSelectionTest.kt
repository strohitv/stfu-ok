package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.PathRules
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.TemplateSelection
import ink.stroh.stfuok.core.domain.WatchPath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Closest-directory rule of the old app (analysis/05 2.1) with SC6 and DEC Q26, Q27. */
class TemplateSelectionTest {

    private val linux = TemplateSelection(PathRules.LINUX)

    @Test
    fun aFileDirectlyInTheDirectoryHasDistanceZero() {
        assertEquals(0, linux.distance("/videos/clip.mp4", path("/videos")))
    }

    @Test
    fun aFileTheFilterDoesNotListDoesNotMatch() {
        assertNull(linux.distance("/videos/clip.avi", path("/videos")))
    }

    @Test
    fun aFileInASubdirectoryOfARecursiveDirectoryIsAsFarAsTheStepsUp() {
        assertEquals(1, linux.distance("/videos/a/clip.mp4", path("/videos", recursive = true)))
        assertEquals(3, linux.distance("/videos/a/b/c/clip.mp4", path("/videos", recursive = true)))
    }

    @Test
    fun aFileInASubdirectoryOfANonRecursiveDirectoryDoesNotMatch() {
        assertNull(linux.distance("/videos/a/clip.mp4", path("/videos", recursive = false)))
    }

    /** SC6: the old upward walk stopped at the root and still matched; here a file outside never matches. */
    @Test
    fun aFileOutsideTheDirectoryDoesNotMatchEvenWhenRecursive() {
        assertNull(linux.distance("/other/clip.mp4", path("/videos", recursive = true)))
        assertNull(linux.distance("/videos2/clip.mp4", path("/videos", recursive = true)))
        assertNull(linux.distance("/clip.mp4", path("/videos", recursive = true)))
    }

    @Test
    fun aTrailingSeparatorOfTheDirectoryMakesNoDifference() {
        assertEquals(0, linux.distance("/videos/clip.mp4", path("/videos/")))
        assertEquals(1, linux.distance("/videos/a/clip.mp4", path("/videos/", recursive = true)))
    }

    /** DEC Q26: directories compare case-insensitively on Windows and macOS, case-sensitively on Linux. */
    @Test
    fun directoryCaseAndSeparatorsFollowTheRuleOfTheOs() {
        val windows = TemplateSelection(PathRules.WINDOWS)

        assertEquals(0, windows.distance("c:\\videos\\clip.mp4", path("C:\\Videos")))
        assertEquals(1, windows.distance("C:/Videos/a/clip.mp4", path("C:\\Videos", recursive = true)))
        assertEquals(0, TemplateSelection(PathRules.MACOS).distance("/videos/clip.mp4", path("/Videos")))
        assertNull(linux.distance("/videos/clip.mp4", path("/Videos")))
    }

    @Test
    fun theClosestDirectoryWinsAndOnATieTheEarlierOne() {
        val outer = path("/videos", recursive = true, templateId = 1)
        val inner = path("/videos/series", recursive = true, templateId = 2)
        val innerAgain = path("/videos/series/", recursive = true, templateId = 3)
        val unrelated = path("/other", recursive = true, templateId = 4)

        assertEquals(inner, linux.closest("/videos/series/s1/clip.mp4", listOf(unrelated, outer, inner, innerAgain)))
        assertEquals(innerAgain, linux.closest("/videos/series/s1/clip.mp4", listOf(innerAgain, inner, outer)))
        assertNull(linux.closest("/elsewhere/clip.mp4", listOf(outer, inner)))
    }

    private fun path(directory: String, recursive: Boolean = false, filter: String = "*.mp4;*.mkv", templateId: Long = 1) =
        WatchPath.newWithDefaults(TestAccounts.A.id, directory, TemplateId(templateId)).copy(recursive = recursive, filterPatterns = filter)
}
