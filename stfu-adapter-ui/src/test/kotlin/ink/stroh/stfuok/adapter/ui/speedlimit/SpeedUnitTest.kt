package ink.stroh.stfuok.adapter.ui.speedlimit

import kotlin.test.Test
import kotlin.test.assertEquals

/** The units of the speed limit row (DEC Q35, S3; legacy MainForm.cs:1159): decimal, factor 1000 per unit. */
class SpeedUnitTest {
    @Test
    fun aNumberInAUnitGivesDecimalBytesPerSecond() {
        assertEquals(
            listOf(7_000L, 7_000_000L, 7_000_000_000L, 7_000_000_000_000L),
            SpeedUnit.entries.map { it.bytesPerSecond(7) },
        )
    }

    /** DEC S3: the largest unit giving a whole number 1..99999; the default of 1,000,000 shows as 1 MByte/s. */
    @Test
    fun aLimitShowsInTheLargestUnitGivingAWholeNumber() {
        assertEquals(
            listOf(
                ShownLimit(1, SpeedUnit.MEGA), ShownLimit(1500, SpeedUnit.KILO), ShownLimit(5, SpeedUnit.TERA),
                ShownLimit(99_999, SpeedUnit.KILO), ShownLimit(100, SpeedUnit.MEGA),
            ),
            listOf(1_000_000L, 1_500_000L, 5_000_000_000_000L, 99_999_000L, 100_000_000L).map(ShownLimit::of),
        )
    }

    /** DEC S3, Q41: a limit no unit shows as a whole number 1..99999 shows in kByte/s, rounded up, within 1..99999. */
    @Test
    fun anyOtherLimitShowsInKiloBytesRoundedUpWithinTheRange() {
        assertEquals(
            listOf(2, 1, 99_999).map { ShownLimit(it, SpeedUnit.KILO) },
            listOf(1_500L, 1L, 100_000_000_000_001L).map(ShownLimit::of),
        )
    }
}
