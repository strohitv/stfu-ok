package ink.stroh.stfuok.adapter.ui.update

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.UpdatePort
import ink.stroh.stfuok.core.port.inbound.UpdaterOptions
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import javafx.beans.property.BooleanProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import java.util.concurrent.Executor

/**
 * "Neue Funktionen von STFU-OK" (old W12, SC14, DEC Q65, W3): the release notes at start when the core has some, or on
 * demand ("Hilfe" > "Neue Funktionen"), and "Beim nächsten Start anzeigen". Port calls run on [core], the properties
 * change on [fx] only.
 */
class ReleaseNotesModel(
    private val updates: UpdatePort,
    private val messages: UiMessages,
    private val core: Executor,
    private val fx: Executor,
    private val caller: CallerContext = CallerContext.LOCAL_DESKTOP,
) {
    /** The notes as Markdown (DEC Q397). */
    val notes: StringProperty = SimpleStringProperty("")

    /** Where a browser shows the notes (DEC Q397), or null. */
    val page: StringProperty = SimpleStringProperty(null)

    /** "Beim nächsten Start anzeigen": the option showReleaseNotes. */
    val showAtStart: BooleanProperty = SimpleBooleanProperty(false)

    /** Shows the dialog; on the JavaFX thread. */
    var onShow: () -> Unit = {}

    private var options: UpdaterOptions? = null

    init {
        showAtStart.addListener { _, _, show ->
            val current = options ?: return@addListener
            if (current.showReleaseNotes == show) return@addListener
            val changed = current.copy(showReleaseNotes = show)
            options = changed
            core.execute { updates.changeOptions(caller, changed) }
        }
    }

    /** Once per start: shows the notes only when the core has some for this start. */
    fun atStart() = core.execute {
        val read = (updates.releaseNotesAtStart(caller) as? UseCaseResult.Success)?.value ?: return@execute
        show(read.text, read.page)
    }

    /** "Hilfe" > "Neue Funktionen": the notes of the installed version, or a text that there are none. */
    fun onDemand() = core.execute {
        val read = (updates.releaseNotes(caller) as? UseCaseResult.Success)?.value
        show(read?.text ?: messages.text("releaseNotes.none"), read?.page)
    }

    /** On the core executor. */
    private fun show(markdown: String, page: String?) {
        val read = (updates.options(caller) as? UseCaseResult.Success)?.value
        fx.execute {
            options = read
            read?.let { showAtStart.set(it.showReleaseNotes) }
            notes.set(markdown)
            this.page.set(page)
            onShow()
        }
    }
}
