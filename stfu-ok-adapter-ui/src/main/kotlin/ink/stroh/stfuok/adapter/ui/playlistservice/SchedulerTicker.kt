package ink.stroh.stfuok.adapter.ui.playlistservice

import ink.stroh.stfuok.core.port.outbound.ScheduledTask
import ink.stroh.stfuok.core.port.outbound.SchedulerPort
import ink.stroh.stfuok.playlistservice.window.Ticker
import java.time.Duration
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * PS7b P8: the window's [Ticker] on stfu-ok's scheduler; each run schedules the next, closing cancels the waiting one.
 * The scheduler's thread runs the action, the JavaFX thread closes, so the state is atomic.
 */
class SchedulerTicker(private val scheduler: SchedulerPort) : Ticker {
    override fun every(period: Duration, action: Runnable): AutoCloseable {
        val closed = AtomicBoolean()
        val next = AtomicReference<ScheduledTask?>()
        fun plan() {
            next.set(
                scheduler.schedule(period) {
                    if (!closed.get()) {
                        action.run()
                        plan()
                    }
                },
            )
        }
        plan()
        return AutoCloseable {
            closed.set(true)
            next.get()?.cancel()
        }
    }
}
