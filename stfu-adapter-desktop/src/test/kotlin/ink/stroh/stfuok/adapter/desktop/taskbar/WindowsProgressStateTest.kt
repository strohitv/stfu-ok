package ink.stroh.stfuok.adapter.desktop.taskbar

import kotlin.test.Test
import kotlin.test.assertEquals

/** The flags of the Windows taskbar interface's SetProgressState (TBPFLAG in ShObjIdl_core.h), AC2b P1. */
class WindowsProgressStateTest {
    @Test
    fun eachStateHasItsWindowsFlag() {
        assertEquals(
            mapOf("OFF" to 0, "INDETERMINATE" to 1, "NORMAL" to 2, "ERROR" to 4, "PAUSED" to 8),
            WindowsProgressState.entries.associate { it.name to it.flag },
        )
    }
}
