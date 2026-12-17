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
}
