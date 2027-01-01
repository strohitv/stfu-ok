package ink.stroh.stfuok.script.api

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/** The built-in functions of every script (ADD 1, analysis/06 1.7, DEC Q85, Q86). */
class BuiltInsTest {

    @TempDir
    lateinit var directory: Path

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

    /** DEC Q86 (b), deliberate difference: the old app took the culture's separator anywhere ("Teil 3, Folge 4" gave "3,"). */
    @Test
    fun aCommaOrADotBelongsToANumberOnlyBetweenTwoDigits() {
        assertEquals(
            listOf("1,5", "1.5", "3", "4", "4", "12"),
            listOf(
                FindNumber("1,5 und 2"), FindNumber("Ep. 1.5"), FindNumber("Teil 3, Folge 4"), FindNumber("Teil 3, Folge 4", 2),
                FindNumber("Folge, 4"), FindNumber("12,"),
            ),
        )
    }

    /** DEC Q86 (b): one separator per number, digits 0-9 only (the old app took any Unicode digit), n < 1 finds nothing. */
    @Test
    fun aNumberHasOneSeparatorAtMostAndOnlyAsciiDigits() {
        assertEquals(
            listOf("1,2", "3", "", "", ""),
            listOf(FindNumber("1,2,3"), FindNumber("1,2,3", 2), FindNumber("Folge \u0663"), FindNumber("Folge 12", 0), FindNumber("Folge 12", -1)),
        )
    }

    /** DEC Q85: UTF-8, a byte order mark is dropped (the old StreamReader detected it). */
    @Test
    fun readFileGivesTheTextWithoutAByteOrderMark() {
        val file = directory.resolve("Folge 1.txt")
        Files.write(file, byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + "Grüße".toByteArray())

        assertEquals("Grüße", ReadFile(file.toString()))
    }

    /** Characterization (analysis/06 1.7): a missing file gives "", other read problems are errors of the script. */
    @Test
    fun readFileGivesNothingForAMissingFileOrADirectory() {
        assertEquals(listOf("", ""), listOf(ReadFile(directory.resolve("fehlt.txt").toString()), ReadFile(directory.toString())))
    }

    /** DEC Q85 (c): every function also in Kotlin spelling, with the same result. */
    @Test
    fun theKotlinSpellingsGiveTheSameResults() {
        val file = directory.resolve("a.txt")
        Files.writeString(file, "Text")

        assertEquals(
            listOf(ReadFile(file.toString()), FindNumber("a 1 b 2", 2), FindNumber("Folge 7"), RemoveLeadingZeros("042")),
            listOf(readFile(file.toString()), findNumber("a 1 b 2", 2), findNumber("Folge 7"), removeLeadingZeros("042")),
        )
    }
}
