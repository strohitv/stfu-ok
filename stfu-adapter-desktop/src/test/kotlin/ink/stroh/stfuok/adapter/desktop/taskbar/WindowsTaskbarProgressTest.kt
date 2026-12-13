package ink.stroh.stfuok.adapter.desktop.taskbar

import ink.stroh.stfuok.core.port.outbound.TaskbarState
import ink.stroh.stfuok.testkit.TaskbarProgressContract
import java.awt.Taskbar
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Windows (DEC G2): window-level progress of java.awt.Taskbar on the event thread, through a fake taskbar and a
 * window that is a name, so no AWT is needed. Windows itself turns a hidden or indeterminate bar into a normal one
 * when it gets a value, so a value goes out only while the bar shows normal, paused or error.
 */
class WindowsTaskbarProgressTest : TaskbarProgressContract() {

    private class FakeWindowTaskbar : WindowTaskbar<String> {
        val calls = mutableListOf<String>()
        var failure: RuntimeException? = null

        override fun setValue(window: String, percent: Int) {
            failure?.let { throw it }
            calls += "$window value $percent"
        }

        override fun setState(window: String, state: Taskbar.State) {
            failure?.let { throw it }
            calls += "$window state $state"
        }
    }

    private val taskbar = FakeWindowTaskbar()
    private val dispatched = mutableListOf<Runnable>()
    private val windows = WindowsTaskbarProgress(taskbar) { dispatched += it }

    override val port get() = windows.also { it.attach("host") }

    override fun breakTheFeature() {
        taskbar.failure = UnsupportedOperationException("no taskbar")
    }

    override fun settle() = runDispatched()

    private fun runDispatched() {
        while (dispatched.isNotEmpty()) dispatched.removeFirst().run()
    }

    private fun shown(): List<String> = runDispatched().let { taskbar.calls.toList() }

    @Test
    fun aValueGoesToTheWindowInPercent() {
        windows.attach("host")
        windows.setState(TaskbarState.NORMAL)

        windows.setProgress(0.256)

        assertEquals(listOf("host state NORMAL", "host value 26"), shown())
    }

    @Test
    fun eachStateHasItsAwtState() {
        windows.attach("host")

        TaskbarState.entries.forEach(windows::setState)

        assertEquals(listOf("OFF", "NORMAL", "INDETERMINATE", "PAUSED", "ERROR").map { "host state $it" }, shown())
    }

    @Test
    fun clearTurnsTheBarOff() {
        windows.attach("host")
        windows.setState(TaskbarState.NORMAL)
        windows.setProgress(0.5)

        windows.clear()

        assertEquals("host state OFF", shown().last())
    }

    @Test
    fun valuesOutsideZeroToOneAreClamped() {
        windows.attach("host")
        windows.setState(TaskbarState.NORMAL)

        listOf(-0.5, 1.5, Double.NaN).forEach(windows::setProgress)

        assertEquals(listOf("host state NORMAL", "host value 0", "host value 100", "host value 0"), shown())
    }

    @Test
    fun aValueWaitsWhileTheBarIsIndeterminateAndFollowsANormalState() {
        windows.attach("host")
        windows.setState(TaskbarState.INDETERMINATE)
        windows.setProgress(0.3)

        windows.setState(TaskbarState.NORMAL)

        assertEquals(listOf("host state INDETERMINATE", "host state NORMAL", "host value 30"), shown())
    }

    /** F1 attaches the Swing host window; what came before is shown then. */
    @Test
    fun withoutAWindowNothingIsShownAndTheWindowGetsTheLastValueAndState() {
        windows.setState(TaskbarState.PAUSED)
        windows.setProgress(0.4)
        val before = shown()

        windows.attach("host")

        assertEquals(listOf(emptyList(), listOf("host state PAUSED", "host value 40")), listOf(before, shown()))
    }

    @Test
    fun everyCallRunsOnTheDispatcher() {
        windows.attach("host")
        windows.setState(TaskbarState.NORMAL)
        windows.setProgress(0.5)

        assertEquals(emptyList(), taskbar.calls)
        assertEquals(3, dispatched.size)
    }
}
