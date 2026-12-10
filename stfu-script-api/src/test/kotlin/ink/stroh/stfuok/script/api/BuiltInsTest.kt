package ink.stroh.stfuok.script.api

import kotlin.test.Test
import kotlin.test.assertEquals

/** The built-in functions of every script (ADD 1, analysis/06 1.7, DEC Q85, Q86). */
class BuiltInsTest {

    /** Characterization: analysis/06 1.7. */
    @Test
    fun removeLeadingZerosDropsTheZerosInFront() {
        assertEquals(listOf("7", "0", "a", ""), listOf("007", "000", "0a", "").map { RemoveLeadingZeros(it) })
    }
}
