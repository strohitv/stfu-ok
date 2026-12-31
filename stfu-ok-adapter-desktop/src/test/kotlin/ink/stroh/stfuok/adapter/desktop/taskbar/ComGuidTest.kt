package ink.stroh.stfuok.adapter.desktop.taskbar

import java.lang.foreign.Arena
import java.lang.foreign.ValueLayout
import kotlin.test.Test
import kotlin.test.assertContentEquals

/** A COM GUID in memory (AC2b P1): Data1-Data3 in the machine's (little-endian) order, Data4 as written. */
class ComGuidTest {
    @Test
    fun theTaskbarListClassIdIsLaidOutAsWindowsExpects() = Arena.ofConfined().use { arena ->
        val guid = comGuid(arena, "56FDF344-FD6D-11d0-958A-006097C9A090")

        assertContentEquals(
            byteArrayOf(0x44, 0xF3.toByte(), 0xFD.toByte(), 0x56, 0x6D, 0xFD.toByte(), 0xD0.toByte(), 0x11, 0x95.toByte(), 0x8A.toByte(), 0x00, 0x60, 0x97.toByte(), 0xC9.toByte(), 0xA0.toByte(), 0x90.toByte()),
            guid.toArray(ValueLayout.JAVA_BYTE),
        )
    }
}
