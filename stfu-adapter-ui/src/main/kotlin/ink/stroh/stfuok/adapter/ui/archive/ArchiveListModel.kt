package ink.stroh.stfuok.adapter.ui.archive

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.inbound.AccountPort
import ink.stroh.stfuok.core.port.inbound.ArchivePort
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.EventPort
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import javafx.beans.property.BooleanProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import java.util.concurrent.Executor

/**
 * The tab "Videos, die nicht hochgeladen werden sollen" (old W1, DEC Q198-Q204): the connected channel's archive, one
 * page at a time. Port calls run on [core] (DEC Q31h), the properties change on [fx] only.
 */
class ArchiveListModel(
    private val accounts: AccountPort,
    private val archive: ArchivePort,
    private val events: EventPort,
    private val messages: UiMessages,
    private val presenter: ArchiveRows,
    private val core: Executor,
    private val fx: Executor,
    private val caller: CallerContext = CallerContext.LOCAL_DESKTOP,
) {
    val rows: ObservableList<ArchiveRow> = FXCollections.observableArrayList()

    /** False without a connected channel: the tab shows "nicht angemeldet" (DEC Q200). */
    val signedIn: BooleanProperty = SimpleBooleanProperty(false)
    val hasPrevious: BooleanProperty = SimpleBooleanProperty(false)
    val hasNext: BooleanProperty = SimpleBooleanProperty(false)

    fun start() = core.execute {
        val channel = connectedChannel()
        fx.execute { signedIn.set(channel != null) }
    }

    /** "Video hinzufügen". */
    fun add(videoFiles: List<String>) {}

    /** "Aus Archiv löschen". */
    fun delete(selected: List<ArchiveRow>) {}

    /** "In Warteschlange verschieben". */
    fun moveBack(selected: List<ArchiveRow>) {}

    /** The authorized channel (SingleAccountPolicy, DEC Q163), or null. On the core executor. */
    private fun connectedChannel(): AccountId? =
        (accounts.accounts(caller) as? UseCaseResult.Success)?.value?.accounts?.firstOrNull { it.authorized }?.account?.id
}
