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
}
