package ink.stroh.stfuok.adapter.desktop.taskbar

import ink.stroh.stfuok.core.port.outbound.TaskbarState
import ink.stroh.stfuok.testkit.TaskbarProgressContract
import kotlin.test.Test
import kotlin.test.assertEquals

/** macOS (DEC G3): the dock progress value of java.awt.Taskbar, which has no states; through a fake dock. */
class MacTaskbarProgressTest : TaskbarProgressContract() {

    private class FakeDock : DockTaskbar {
        val calls = mutableListOf<String>()
        var failure: RuntimeException? = null

        override fun setProgress(percent: Int) {
            failure?.let { throw it }
            calls += "progress $percent"
        }

        override fun refreshIcon() {
            failure?.let { throw it }
            calls += "icon"
        }
    }

    private val dock = FakeDock()
    private val dispatched = mutableListOf<Runnable>()
    private val mac = MacTaskbarProgress(dock) { dispatched += it }

    override val port get() = mac

    override fun breakTheFeature() {
        dock.failure = UnsupportedOperationException("no dock progress")
    }

    override fun settle() = runDispatched()

    private fun runDispatched() {
        while (dispatched.isNotEmpty()) dispatched.removeFirst().run()
    }

    private fun shown(): List<String> = runDispatched().let { dock.calls.toList() }

    /** JDK-8300037: the icon is set again once before the first progress, so the dock shows it in a jpackage app. */
    @Test
    fun theFirstValueSetsTheIconAgainThenTheProgressInPercent() {
        mac.setState(TaskbarState.NORMAL)
        mac.setProgress(0.256)
        mac.setProgress(0.5)

        assertEquals(listOf("icon", "progress 26", "progress 50"), shown())
    }

    @Test
    fun clearHidesTheProgress() {
        mac.setState(TaskbarState.NORMAL)
        mac.setProgress(0.5)

        mac.clear()

        assertEquals("progress -1", shown().last())
    }

    @Test
    fun noneHidesTheProgressAndAValueStaysHiddenUntilAnotherState() {
        mac.setState(TaskbarState.NORMAL)
        mac.setProgress(0.5)
        mac.setState(TaskbarState.NONE)
        mac.setProgress(0.6)

        mac.setState(TaskbarState.PAUSED)

        assertEquals(listOf("icon", "progress 50", "progress -1", "progress 60"), shown())
    }

    /** The dock has no states: indeterminate, paused and error keep the value shown. */
    @Test
    fun theOtherStatesKeepTheValue() {
        mac.setState(TaskbarState.NORMAL)
        mac.setProgress(0.5)

        listOf(TaskbarState.INDETERMINATE, TaskbarState.PAUSED, TaskbarState.ERROR).forEach(mac::setState)

        assertEquals(listOf("icon", "progress 50", "progress 50", "progress 50", "progress 50"), shown())
    }

    @Test
    fun valuesOutsideZeroToOneAreClamped() {
        mac.setState(TaskbarState.NORMAL)

        listOf(-0.5, 1.5, Double.NaN).forEach(mac::setProgress)

        assertEquals(listOf("icon", "progress 0", "progress 100", "progress 0"), shown())
    }

    @Test
    fun everyCallRunsOnTheDispatcher() {
        mac.setState(TaskbarState.NORMAL)
        mac.setProgress(0.5)

        assertEquals(emptyList(), dock.calls)
        assertEquals(2, dispatched.size)
    }
}
