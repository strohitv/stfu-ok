package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.domain.PathRules
import kotlin.test.Test
import kotlin.test.assertEquals

/** The path rules of the running system come from its os.name (DEC L3). */
class PathRulesTest {
    @Test
    fun linuxAndUnknownSystemsGetTheLinuxRules() {
        assertEquals(PathRules.LINUX, PathRules.forOsName("Linux"))
        assertEquals(PathRules.LINUX, PathRules.forOsName("FreeBSD"))
    }

    @Test
    fun windowsGetsTheWindowsRules() {
        assertEquals(PathRules.WINDOWS, PathRules.forOsName("Windows 11"))
        assertEquals(PathRules.WINDOWS, PathRules.forOsName("Windows Server 2025"))
    }

    @Test
    fun macOsGetsTheMacOsRules() {
        assertEquals(PathRules.MACOS, PathRules.forOsName("Mac OS X"))
    }

    /** DEC T1, Q156: Windows needs a drive with a separator or a UNC path; macOS and Linux a leading "/". */
    @Test
    fun onlyAbsolutePathsCountAsAbsolute() {
        val paths = listOf("C:\\videos", "d:/videos", "\\\\server\\share", "/videos", "C:videos", "videos", "", "  ")

        assertEquals(
            listOf(
                listOf(true, true, true, false, false, false, false, false),
                listOf(false, false, false, true, false, false, false, false),
                listOf(false, false, false, true, false, false, false, false),
            ),
            listOf(PathRules.WINDOWS, PathRules.MACOS, PathRules.LINUX).map { rules -> paths.map(rules::isAbsolute) },
        )
    }
}
