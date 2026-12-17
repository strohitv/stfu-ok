package ink.stroh.stfuok.adapter.ui.archive

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.port.inbound.AccountPort
import ink.stroh.stfuok.core.port.inbound.ArchivePort
import ink.stroh.stfuok.core.port.inbound.ArchiveQuery
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.EventPort
import ink.stroh.stfuok.core.port.inbound.Subscription
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import javafx.beans.property.BooleanProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import java.time.Duration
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

    private var subscription: Subscription? = null

    fun start() = core.execute {
        subscription = (events.subscribe(caller, Duration.ZERO) { } as? UseCaseResult.Success)?.value
        read()
    }

    /** On the core executor. */
    private fun read() {
        val channel = connectedChannel()
        if (channel == null) {
            fx.execute { signedIn.set(false) }
            return
        }
        val page = (archive.list(caller, ArchiveQuery(channel, PageRequest(0, PAGE_SIZE))) as? UseCaseResult.Success)?.value ?: return
        val shown = page.items.map(presenter::row)
        fx.execute {
            signedIn.set(true)
            rows.setAll(shown)
        }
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

    private companion object {
        const val PAGE_SIZE = 50
    }
}
