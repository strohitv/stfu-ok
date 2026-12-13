package ink.stroh.stfuok.adapter.desktop.taskbar

import ink.stroh.stfuok.core.port.outbound.TaskbarState
import ink.stroh.stfuok.testkit.TaskbarProgressContract
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Linux (DEC G4): the Unity LauncherEntry Update signal, shown by KDE Plasma and the Ubuntu dock or Dash to Dock;
 * through fake signals and an executor the test runs.
 */
class UnityTaskbarProgressTest : TaskbarProgressContract() {

    private class FakeSignals : LauncherSignals {
        val sent = mutableListOf<String>()
        var failure: RuntimeException? = null

        override fun update(appUri: String, progress: Double, progressVisible: Boolean, urgent: Boolean) {
            failure?.let { throw it }
            sent += "$appUri progress=$progress visible=$progressVisible urgent=$urgent"
        }
    }

    private val signals = FakeSignals()
    private val pending = mutableListOf<Runnable>()
    private val unity = UnityTaskbarProgress(signals, "stfu-ok.desktop") { pending += it }

    override val port get() = unity

    override fun breakTheFeature() {
        signals.failure = IllegalStateException("bus gone")
    }

    override fun settle() = runPending()

    private fun runPending() {
        while (pending.isNotEmpty()) pending.removeFirst().run()
    }

    private fun sent(): List<String> = runPending().let { signals.sent.map { it.removePrefix("application://stfu-ok.desktop ") } }

    @Test
    fun theSignalNamesTheDesktopFileAsApplicationUri() {
        unity.setState(TaskbarState.NORMAL)

        runPending()
        assertEquals("application://stfu-ok.desktop progress=0.0 visible=true urgent=false", signals.sent.single())
    }

    @Test
    fun aValueIsSentWhileTheProgressIsVisible() {
        unity.setState(TaskbarState.NORMAL)

        unity.setProgress(0.25)

        assertEquals(listOf("progress=0.0 visible=true urgent=false", "progress=0.25 visible=true urgent=false"), sent())
    }

    @Test
    fun errorAsksForAttention() {
        unity.setState(TaskbarState.NORMAL)
        unity.setProgress(0.5)

        unity.setState(TaskbarState.ERROR)

        assertEquals("progress=0.5 visible=true urgent=true", sent().last())
    }

    /** The launcher API has no indeterminate or paused bar: the current value stays visible. */
    @Test
    fun indeterminateAndPausedShowTheCurrentValue() {
        unity.setState(TaskbarState.NORMAL)
        unity.setProgress(0.5)

        unity.setState(TaskbarState.INDETERMINATE)
        unity.setState(TaskbarState.PAUSED)

        assertEquals(List(2) { "progress=0.5 visible=true urgent=false" }, sent().takeLast(2))
    }

    @Test
    fun noneAndClearHideTheProgressAndEndTheAttention() {
        unity.setState(TaskbarState.ERROR)
        unity.setProgress(0.5)
        unity.setState(TaskbarState.NONE)
        unity.setProgress(0.6)
        unity.setState(TaskbarState.ERROR)

        unity.clear()

        assertEquals(
            listOf(
                "progress=0.0 visible=true urgent=true", "progress=0.5 visible=true urgent=true",
                "progress=0.5 visible=false urgent=false", "progress=0.6 visible=true urgent=true",
                "progress=0.0 visible=false urgent=false",
            ),
            sent(),
        )
    }

    @Test
    fun valuesOutsideZeroToOneAreClamped() {
        unity.setState(TaskbarState.NORMAL)

        listOf(-0.5, 1.5, Double.NaN).forEach(unity::setProgress)

        assertEquals(listOf("progress=0.0", "progress=1.0", "progress=0.0"), sent().drop(1).map { it.substringBefore(' ') })
    }

    @Test
    fun signalsGoOutInOrderOnlyOnTheExecutor() {
        unity.setState(TaskbarState.NORMAL)
        unity.setProgress(0.1)
        unity.setProgress(0.2)

        assertEquals(emptyList(), signals.sent)
        assertEquals(listOf("progress=0.0", "progress=0.1", "progress=0.2"), sent().map { it.substringBefore(' ') })
    }
}
