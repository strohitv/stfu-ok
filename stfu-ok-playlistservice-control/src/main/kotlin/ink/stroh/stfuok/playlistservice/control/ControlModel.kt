package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.playlistservice.window.Ticker
import javafx.beans.property.BooleanProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import java.time.Duration
import java.util.concurrent.Executor

/**
 * The control program's window model (DEC Q302, PS7c): the state line of the [target] service. [check] runs on
 * [worker] (it may wait for the service), the properties change on [fx]; while shown the state is read every 10 s.
 * Start, stop and the log folder exist only for the service on this computer (DEC Q314 c).
 */
class ControlModel(
    private val texts: ControlTexts,
    private val worker: Executor,
    private val fx: Executor,
    private val ticker: Ticker,
    private val target: () -> ServiceTarget,
    private val check: (ServiceTarget) -> LocalServiceState,
) {
    val state: StringProperty = SimpleStringProperty("")
    val localActions: BooleanProperty = SimpleBooleanProperty()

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
        val shown = target()
        val current = check(shown)
        fx.execute {
            state.set(current.text(texts))
            localActions.set(shown is ServiceTarget.Local)
        }
    }

    private companion object {
        val PERIOD: Duration = Duration.ofSeconds(10)
    }
}
