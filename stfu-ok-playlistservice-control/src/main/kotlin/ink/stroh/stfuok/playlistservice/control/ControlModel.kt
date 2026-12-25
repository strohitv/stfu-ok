package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.playlistservice.window.Ticker
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import java.time.Duration
import java.util.concurrent.Executor

/**
 * The control program's window model (DEC Q302, PS7c): the state line of the service. [check] runs on [worker]
 * (it may wait for the service), the properties change on [fx]; while shown the state is read every 10 s.
 */
class ControlModel(
    private val texts: ControlTexts,
    private val worker: Executor,
    private val fx: Executor,
    private val ticker: Ticker,
    private val check: () -> LocalServiceState,
) {
    val state: StringProperty = SimpleStringProperty("")

    private var ticking: AutoCloseable? = null

    fun shown() {
        refresh()
        ticking = ticker.every(PERIOD) { refresh() }
    }

    fun hidden() {
        ticking?.close()
        ticking = null
    }

    fun refresh() = worker.execute {
        val current = check()
        fx.execute { state.set(current.text(texts)) }
    }

    private companion object {
        val PERIOD: Duration = Duration.ofSeconds(10)
    }
}
