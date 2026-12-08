package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.PathRules
import kotlin.test.Test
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
}
