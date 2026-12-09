package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.PathRules
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PathRulesTest {

    private val linux = PathRules.LINUX

    /** DEC Q27: exact matching; the .NET quirk ("*.mp4" matching "x.mp4x") is not ported. */
    @Test
    fun aStarPatternMatchesTheWholeName() {
        assertTrue(linux.matchesFilter("clip.mp4", "*.mp4"))
        assertFalse(linux.matchesFilter("clip.mkv", "*.mp4"))
        assertFalse(linux.matchesFilter("clip.mp4x", "*.mp4"))
        assertTrue(linux.matchesFilter("a+b (1).mp4", "a+b (1).mp4"))
    }

    @Test
    fun aQuestionMarkMatchesExactlyOneCharacter() {
        assertTrue(linux.matchesFilter("clip1.mp4", "clip?.mp4"))
        assertFalse(linux.matchesFilter("clip12.mp4", "clip?.mp4"))
        assertFalse(linux.matchesFilter("clip.mp4", "clip?.mp4"))
    }

    /** DEC Q28e: parts are trimmed and empty parts ignored. */
    @Test
    fun patternsAreSeparatedBySemicolonsAndTrimmed() {
        assertTrue(linux.matchesFilter("x.mp4", " *.mp4 ; ;*.mkv"))
        assertTrue(linux.matchesFilter("x.mkv", " *.mp4 ; ;*.mkv"))
        assertFalse(linux.matchesFilter("x.avi", " *.mp4 ; ;*.mkv"))
        assertFalse(linux.matchesFilter("x.mp4", " ; "))
    }

    /** DEC Q26: case-insensitive on Windows and macOS, case-sensitive on Linux. */
    @Test
    fun filterCaseFollowsTheRuleOfTheOs() {
        assertTrue(PathRules.WINDOWS.matchesFilter("CLIP.MP4", "*.mp4"))
        assertTrue(PathRules.MACOS.matchesFilter("CLIP.MP4", "*.mp4"))
        assertFalse(PathRules.LINUX.matchesFilter("CLIP.MP4", "*.mp4"))
    }

    /** Move after upload: the file name after any separator, and a join with the separator the directory uses. */
    @Test
    fun aFileNameIsTakenAndJoinedWithTheSeparatorOfTheDirectory() {
        assertEquals("clip.mp4", PathRules.WINDOWS.fileName("C:\\Videos/sub\\clip.mp4"))
        assertEquals("clip.mp4", PathRules.LINUX.fileName("/videos/clip.mp4"))
        assertEquals("D:\\Done\\clip.mp4", PathRules.WINDOWS.resolve("D:\\Done", "clip.mp4"))
        assertEquals("D:/Done/clip.mp4", PathRules.WINDOWS.resolve("D:/Done", "clip.mp4"))
        assertEquals("D:\\clip.mp4", PathRules.WINDOWS.resolve("D:\\", "clip.mp4"))
        assertEquals("/done/clip.mp4", PathRules.LINUX.resolve("/done/", "clip.mp4"))
    }
}
