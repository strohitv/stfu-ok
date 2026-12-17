package ink.stroh.stfuok.adapter.ui.speedlimit

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.BandwidthLimit
import ink.stroh.stfuok.core.port.inbound.BandwidthLimitPort
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import javafx.beans.property.BooleanProperty
import javafx.beans.property.IntegerProperty
import javafx.beans.property.ObjectProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleIntegerProperty
import javafx.beans.property.SimpleObjectProperty
import java.util.concurrent.Executor

/**
 * The speed limit row under the queue (DEC Q152, S1-S3): checkbox, number and unit. Reads the limit once at start;
 * port calls on the core executor (DEC Q31h), the properties change on the JavaFX thread only.
 */
class SpeedLimitModel(
    private val port: BandwidthLimitPort,
    private val messages: UiMessages,
    private val core: Executor,
    private val fx: Executor,
    private val caller: CallerContext = CallerContext.LOCAL_DESKTOP,
) {
    val enabled: BooleanProperty = SimpleBooleanProperty()
    val number: IntegerProperty = SimpleIntegerProperty(DEFAULT.number)
    val unit: ObjectProperty<SpeedUnit> = SimpleObjectProperty(DEFAULT.unit)

    /** Gets the German text of a refusal, on the JavaFX thread. */
    var onError: (String) -> Unit = {}

    /** True while the row shows a limit read from the port, which must not go back to it. */
    private var filling = false

    init {
        enabled.addListener { _, _, _ -> changed() }
        number.addListener { _, _, _ -> changed() }
        unit.addListener { _, _, _ -> changed() }
    }

    fun start() = core.execute { read() }

    /** On the core executor. */
    private fun read() {
        val read = port.bandwidthLimit(caller)
        when (read) {
            is UseCaseResult.Success -> fx.execute { fill(read.value) }
            is UseCaseResult.Failure -> fx.execute { onError(messages.text(read.error.message)) }
        }
    }

    /** A change by the user, on the JavaFX thread: sets the limit at once (DEC Q38, Q152). */
    private fun changed() {
        if (filling) return
        val limit = BandwidthLimit(enabled.get(), unit.get().bytesPerSecond(number.get()))
        core.execute {
            val set = port.setBandwidthLimit(caller, limit)
            if (set is UseCaseResult.Failure) {
                fx.execute { onError(messages.text(set.error.message)) }
                read()
            }
        }
    }

    private fun fill(limit: BandwidthLimit) {
        val shown = ShownLimit.of(limit.bytesPerSecond)
        filling = true
        try {
            enabled.set(limit.enabled)
            number.set(shown.number)
            unit.set(shown.unit)
        } finally {
            filling = false
        }
    }

    companion object {
        /** The old app's start: 1 MByte/s, the domain default (DEC Q36, S3). */
        private val DEFAULT = ShownLimit.of(BandwidthLimit().bytesPerSecond)
    }
}
