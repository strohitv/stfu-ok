package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.playlistservice.window.Ticker
import java.time.Duration

/** A [Ticker] the test runs by hand; it records the periods and whether each one is still open. */
class ManualTicker : Ticker {
    private class Entry(val period: Duration, val action: Runnable) {
        var open = true
    }

    private val entries = mutableListOf<Entry>()

    val periods: List<Duration> get() = entries.filter { it.open }.map { it.period }

    override fun every(period: Duration, action: Runnable): AutoCloseable {
        val entry = Entry(period, action)
        entries += entry
        return AutoCloseable { entry.open = false }
    }

    fun tick() = entries.filter { it.open }.forEach { it.action.run() }
}
