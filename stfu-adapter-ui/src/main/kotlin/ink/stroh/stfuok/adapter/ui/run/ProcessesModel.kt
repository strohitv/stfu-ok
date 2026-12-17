package ink.stroh.stfuok.adapter.ui.run

import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.RunControlPort
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.outbound.ProcessInfo
import javafx.beans.property.BooleanProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import java.util.concurrent.Executor

/**
 * The dialog "Prozesse wählen" (old W10, DEC Q212): the running programs with a tick each. Port calls run on [core]
 * (DEC Q31h), the rows change on [fx] only.
 */
class ProcessesModel(
    private val runs: RunControlPort,
    private val core: Executor,
    private val fx: Executor,
    private val caller: CallerContext = CallerContext.LOCAL_DESKTOP,
) {
    /** Name and Beschreibung in the core's order (by name). */
    val rows: ObservableList<ProcessRow> = FXCollections.observableArrayList()

    /** Shows the dialog, once the programs are read; on the JavaFX thread. */
    var onOpen: () -> Unit = {}

    /** Reads the programs; those in [chosen] that still run are ticked. */
    fun open(chosen: Set<Long>) = core.execute {
        val read = (runs.programs(caller) as? UseCaseResult.Success)?.value ?: return@execute
        fx.execute {
            show(read, chosen)
            onOpen()
        }
    }

    /** "Aktualisieren": reads again, keeping the ticks. JavaFX thread only. */
    fun refresh() {
        val ticked = chosen()
        core.execute {
            val read = (runs.programs(caller) as? UseCaseResult.Success)?.value ?: return@execute
            fx.execute { show(read, ticked) }
        }
    }

    /** The ticked process ids. JavaFX thread only. */
    fun chosen(): Set<Long> = rows.filter { it.chosen.get() }.map { it.pid }.toSet()

    private fun show(read: List<ProcessInfo>, chosen: Set<Long>) =
        rows.setAll(read.map { ProcessRow(it.pid, it.name, it.description, SimpleBooleanProperty(it.pid in chosen)) })
}

/** One running program; [chosen] is its tick. */
data class ProcessRow(val pid: Long, val name: String, val description: String, val chosen: BooleanProperty)
