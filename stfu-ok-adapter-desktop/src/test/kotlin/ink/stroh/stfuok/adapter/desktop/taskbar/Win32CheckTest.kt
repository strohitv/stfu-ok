package ink.stroh.stfuok.adapter.desktop.taskbar

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** AC2b test 7: an error answer (a negative HRESULT) of the taskbar interface becomes an exception that names the call. */
class Win32CheckTest {
    @Test
    fun aNegativeAnswerThrowsWithTheCallAndTheCode() {
        val failure = assertFailsWith<IllegalStateException> { Win32.check(0x80004005.toInt(), "SetProgressValue") }

        assertEquals("SetProgressValue failed: 0x80004005", failure.message)
    }

    @Test
    fun successAndFalseAreNoError() {
        Win32.check(0, "SetProgressValue")
        Win32.check(1, "CoInitializeEx")
    }
}
