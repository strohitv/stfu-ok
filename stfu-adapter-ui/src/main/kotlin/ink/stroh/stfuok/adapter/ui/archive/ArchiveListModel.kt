package ink.stroh.stfuok.adapter.ui.archive

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.PageRequest
import ink.stroh.stfuok.core.port.inbound.AccountPort
import ink.stroh.stfuok.core.port.inbound.AddToArchive
import ink.stroh.stfuok.core.port.inbound.ArchivePort
import ink.stroh.stfuok.core.port.inbound.ArchiveQuery
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.DeleteArchiveEntry
import ink.stroh.stfuok.core.port.inbound.EventPort
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.MoveBackToQueue
import ink.stroh.stfuok.core.port.inbound.Subscription
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import javafx.beans.property.BooleanProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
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

    /** "Seite x von y" (DEC Q201). */
    val pageText: StringProperty = SimpleStringProperty("")

    /** Shows a German error text; on the JavaFX thread. */
    var onError: (String) -> Unit = {}

    /** The page shown, from 0; changed on the JavaFX thread only, read again by events on the core executor. */
    @Volatile
    private var page = 0

    private var subscription: Subscription? = null

    fun start() = core.execute {
        subscription = (events.subscribe(caller, Duration.ZERO) { if (it.type in READ_AGAIN) read(page) } as? UseCaseResult.Success)?.value
        read()
    }

    /** Ends following the events, when the view closes. */
    fun stop() = core.execute {
        subscription?.close()
        subscription = null
    }

    /** "Weiter": the next page, if there is one. */
    fun next() {
        if (hasNext.get()) show(page + 1)
    }

    /** "Zurück": the previous page, if there is one. */
    fun previous() {
        if (hasPrevious.get()) show(page - 1)
    }

    private fun show(wanted: Int) = core.execute { read(wanted) }

    /** On the core executor. */
    private fun read(wanted: Int = 0) {
        val channel = connectedChannel()
        if (channel == null) {
            fx.execute {
                signedIn.set(false)
                rows.clear()
                pageText.set("")
                hasPrevious.set(false)
                hasNext.set(false)
            }
            return
        }
        val read = (archive.list(caller, ArchiveQuery(channel, PageRequest(wanted * PAGE_SIZE, PAGE_SIZE))) as? UseCaseResult.Success)?.value ?: return
        val shown = read.items.map(presenter::row)
        val pages = maxOf(1, (read.total + PAGE_SIZE - 1) / PAGE_SIZE)
        if (wanted >= pages) return read(pages - 1)
        fx.execute {
            signedIn.set(true)
            page = wanted
            rows.setAll(shown)
            pageText.set(messages.text("archive.page", wanted + 1, pages))
            hasPrevious.set(wanted > 0)
            hasNext.set(wanted + 1 < pages)
        }
    }

    /**
     * Runs [action] for every row in list order on the core executor, without confirmation; failures are skipped and
     * listed in one message afterwards (DEC Q203). Nothing happens without a channel.
     */
    private fun forEach(selected: List<ArchiveRow>, action: (ArchiveRow) -> UseCaseResult<*>) = core.execute {
        connectedChannel() ?: return@execute
        val failures = selected.mapNotNull { row ->
            (action(row) as? UseCaseResult.Failure)?.let { "${row.path}: ${messages.text(it.error.message)}" }
        }
        if (failures.isNotEmpty()) {
            val text = messages.text("archive.failed", failures.joinToString("\n"))
            fx.execute { onError(text) }
        }
    }

    /** "Video hinzufügen". */
    fun add(videoFiles: List<String>) = core.execute {
        val channel = connectedChannel() ?: return@execute
        val result = archive.add(caller, AddToArchive(channel, videoFiles))
        if (result is UseCaseResult.Failure) fx.execute { onError(messages.text(result.error.message)) }
    }

    /** "Aus Archiv löschen". */
    fun delete(selected: List<ArchiveRow>) = forEach(selected) { archive.delete(caller, DeleteArchiveEntry(it.id)) }

    /** "In Warteschlange verschieben". */
    fun moveBack(selected: List<ArchiveRow>) = forEach(selected) { archive.moveBack(caller, MoveBackToQueue(it.id)) }

    /** The authorized channel (SingleAccountPolicy, DEC Q163), or null. On the core executor. */
    private fun connectedChannel(): AccountId? =
        (accounts.accounts(caller) as? UseCaseResult.Success)?.value?.accounts?.firstOrNull { it.authorized }?.account?.id

    private companion object {
        const val PAGE_SIZE = 50
        val READ_AGAIN = setOf(
            EventType.ARCHIVE_ENTRY_ADDED, EventType.ARCHIVE_ENTRY_REMOVED, EventType.ACCOUNT_SIGNED_IN, EventType.ACCOUNT_SIGNED_OUT,
        )
    }
}
