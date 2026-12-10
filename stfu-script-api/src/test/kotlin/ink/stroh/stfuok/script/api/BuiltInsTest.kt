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

    @Test
    fun findNumberGivesTheNthRunOfDigitsOrNothing() {
        assertEquals(
            listOf("12", "3", "4", "", "7"),
            listOf(FindNumber("Folge 12"), FindNumber("Teil 3 Folge 4"), FindNumber("Teil 3 Folge 4", 2), FindNumber("Teil 3 Folge 4", 3), FindNumber("-7")),
        )
    }
}
