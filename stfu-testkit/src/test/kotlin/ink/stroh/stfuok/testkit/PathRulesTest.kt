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
}
