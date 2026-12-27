package ink.stroh.stfuok.adapter.desktop.taskbar

import java.lang.foreign.Arena
import java.lang.foreign.MemorySegment
import java.lang.foreign.ValueLayout

/** The COM GUID [text] ("xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx") in [arena], as Windows lays it out (AC2b P1). */
internal fun comGuid(arena: Arena, text: String): MemorySegment {
    val hex = text.replace("-", "")
    val guid = arena.allocate(16, 4)
    guid.set(ValueLayout.JAVA_INT, 0, hex.substring(0, 8).toLong(16).toInt())
    guid.set(ValueLayout.JAVA_SHORT, 4, hex.substring(8, 12).toInt(16).toShort())
    guid.set(ValueLayout.JAVA_SHORT, 6, hex.substring(12, 16).toInt(16).toShort())
    for (i in 0 until 8) guid.set(ValueLayout.JAVA_BYTE, 8L + i, hex.substring(16 + 2 * i, 18 + 2 * i).toInt(16).toByte())
    return guid
}
