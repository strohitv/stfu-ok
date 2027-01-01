package ink.stroh.stfuok.adapter.ui.paths

import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.inbound.AccountPort
import ink.stroh.stfuok.core.port.inbound.AutoUploaderPort
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.EventPort
import ink.stroh.stfuok.core.port.inbound.EventType
import ink.stroh.stfuok.core.port.inbound.Subscription
import ink.stroh.stfuok.core.port.inbound.TemplatePort
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.inbound.WatchPathPort
import javafx.beans.property.BooleanProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import java.time.Duration
import java.util.concurrent.Executor

/**
 * The tab "Zu überwachende Pfade" (DEC Q161, Q163): the directories of the connected channel with their mode and
 * last detected file. Port calls run on [core] (DEC Q31h), the properties change on [fx] only. Subscribes first,
 * then reads; path, mode, run and account events read everything again.
 */
class PathListModel(
    private val accounts: AccountPort,
    private val watchPaths: WatchPathPort,
    private val templates: TemplatePort,
    private val autoUploader: AutoUploaderPort,
    private val events: EventPort,
    private val presenter: WatchPathPresenter,
    private val core: Executor,
    private val fx: Executor,
    private val caller: CallerContext = CallerContext.LOCAL_DESKTOP,
) {
    val rows: ObservableList<WatchPathRow> = FXCollections.observableArrayList()

    /** False without a connected channel: the tab shows "nicht angemeldet" (DEC Q163). */
    val signedIn: BooleanProperty = SimpleBooleanProperty(false)

    private var subscription: Subscription? = null

    fun start() = core.execute {
        subscription = (events.subscribe(caller, Duration.ZERO) { if (it.type in READ_AGAIN) read() } as? UseCaseResult.Success)?.value
        read()
    }

    /** Ends following the events, when the view closes. */
    fun stop() = core.execute {
        subscription?.close()
        subscription = null
    }

    /** On the core executor. */
    private fun read() {
        val channel = connectedChannel()
        if (channel == null) {
            fx.execute { show(false, emptyList()) }
            return
        }
        val paths = (watchPaths.list(caller, channel) as? UseCaseResult.Success)?.value ?: return
        val listed = (templates.list(caller, channel) as? UseCaseResult.Success)?.value.orEmpty()
        val names = listed.associate { it.id to it.name } +
            binnedTemplatesOf(paths, listed, templates, caller).associate { it.id to presenter.binnedName(it.name) }
        val modes = (autoUploader.directoryModes(caller) as? UseCaseResult.Success)?.value.orEmpty()
        val shown = paths.map { presenter.row(it, names, modes[it.id]) }
        fx.execute { show(true, shown) }
    }

    /** The authorized channel (SingleAccountPolicy, DEC Q163), or null. On the core executor. */
    private fun connectedChannel(): AccountId? =
        (accounts.accounts(caller) as? UseCaseResult.Success)?.value?.accounts?.firstOrNull { it.authorized }?.account?.id

    private fun show(connected: Boolean, shown: List<WatchPathRow>) {
        signedIn.set(connected)
        rows.setAll(shown)
    }

    private companion object {
        val READ_AGAIN = setOf(
            EventType.WATCH_PATH_ADDED, EventType.WATCH_PATH_CHANGED, EventType.WATCH_PATH_REMOVED, EventType.DIRECTORY_MODE_CHANGED,
            EventType.RUN_STATE_CHANGED, EventType.ACCOUNT_SIGNED_IN, EventType.ACCOUNT_SIGNED_OUT,
        )
    }
}
