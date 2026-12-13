package ink.stroh.stfuok.testkit

import ink.stroh.stfuok.core.port.outbound.TaskbarProgressPort
import ink.stroh.stfuok.core.port.outbound.TaskbarState
import org.junit.jupiter.api.Test

/**
 * What every taskbar adapter does (spec/08 Tests, DEC G6, G7): no call ever throws, whatever the value, and also when
 * the platform feature is missing or fails.
 */
abstract class TaskbarProgressContract {
    protected abstract val port: TaskbarProgressPort

    /** Makes the platform feature missing or failing from now on. */
    protected abstract fun breakTheFeature()

    /** Lets an adapter that works on another thread finish what it was given. */
    protected open fun settle() {}

    private fun everything() {
        listOf(0.0, 0.25, 1.0, -0.5, 1.5, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY).forEach(port::setProgress)
        TaskbarState.entries.forEach { state ->
            port.setState(state)
            port.setProgress(0.5)
        }
        port.clear()
        port.clear()
        port.setProgress(0.75)
        settle()
    }

    @Test
    fun anyValueEveryStateAndClearAreAccepted() = everything()

    @Test
    fun nothingThrowsWhenTheFeatureIsMissingOrFails() {
        breakTheFeature()

        everything()
    }
}
