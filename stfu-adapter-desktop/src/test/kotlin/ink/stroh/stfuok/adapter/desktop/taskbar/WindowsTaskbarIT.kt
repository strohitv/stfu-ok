package ink.stroh.stfuok.adapter.desktop.taskbar

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.condition.EnabledOnOs
import org.junit.jupiter.api.condition.OS
import java.lang.foreign.MemorySegment
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The Windows taskbar interface and the window finder on real windows (AC2b P1, P2, P6); Windows only. */
@EnabledOnOs(OS.WINDOWS)
class WindowsTaskbarIT {
    private val title = "stfu-ok taskbar test ${UUID.randomUUID()}"
    private val opened = mutableListOf<MemorySegment>()
    private val taskbar = NativeWindowsTaskbar()

    private fun open(visible: Boolean) = TestWindows.open(title, visible).also { opened += it }

    @AfterEach
    fun close() {
        taskbar.close()
        opened.forEach(TestWindows::destroy)
    }

    @Test
    fun theFinderFindsTheShownWindowOfThisProcessByItsTitle() {
        val window = open(visible = true)

        assertEquals(window.address(), NativeWindowFinder.find(title))
    }

    @Test
    fun aTitleNoWindowHasGivesNone() {
        open(visible = true)

        assertNull(NativeWindowFinder.find("$title, but another one"))
    }

    @Test
    fun aHiddenWindowWithTheTitleIsNotFound() {
        open(visible = false)

        assertNull(NativeWindowFinder.find(title))
    }

    @Test
    fun theTaskbarAcceptsAValueAndEveryStateOnAShownWindow() {
        val window = open(visible = true).address()

        taskbar.setState(window, WindowsProgressState.NORMAL)
        taskbar.setValue(window, 40)
        WindowsProgressState.entries.forEach { taskbar.setState(window, it) }
    }

    /** Seen in CI (run 52150761965): Windows answers success for a window that does not exist, so there is no error to guard. */
    @Test
    fun anInvalidWindowIsAcceptedWithoutAnError() {
        taskbar.setValue(0L, 40)
        taskbar.setState(0L, WindowsProgressState.NORMAL)
    }

    @Test
    fun closingTwiceAndUsingItAgainAfterCloseWork() {
        val window = open(visible = true).address()
        taskbar.setState(window, WindowsProgressState.NORMAL)

        taskbar.close()
        taskbar.close()
        taskbar.setValue(window, 10)
    }
}
