package ink.stroh.stfuok.playlistservice.window

import java.time.Duration

/** A ticker the test moves by hand (no real time, PS7a 21). */
class ManualTicker : Ticker {
    private class Entry(val period: Duration, val action: Runnable) {
        var stopped = false
    }

    private val entries = mutableListOf<Entry>()

    override fun every(period: Duration, action: Runnable): AutoCloseable {
        val entry = Entry(period, action)
        entries += entry
        return AutoCloseable { entry.stopped = true }
    }

    /** The periods of the running repetitions. */
    val running: List<Duration> get() = entries.filterNot { it.stopped }.map { it.period }

    /** One tick of every running repetition. */
    fun tick() = entries.filterNot { it.stopped }.forEach { it.action.run() }
}
