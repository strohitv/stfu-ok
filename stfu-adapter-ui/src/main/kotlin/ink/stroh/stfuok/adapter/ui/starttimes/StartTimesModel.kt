package ink.stroh.stfuok.adapter.ui.starttimes

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.port.inbound.AccountPort
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.RunControlPort
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import java.time.Clock
import java.util.concurrent.Executor

/**
 * The dialog "Veröffentlichungsstartzeiten wählen" (old W9 with one C5 per path, DEC Q185-Q188): the active paths of
 * every account and the global row. Port calls run on [core] (DEC Q31h), the properties change on [fx] only.
 */
class StartTimesModel(
    private val runs: RunControlPort,
    private val accounts: AccountPort,
    private val messages: UiMessages,
    private val clock: Clock,
    private val core: Executor,
    private val fx: Executor,
    private val caller: CallerContext = CallerContext.LOCAL_DESKTOP,
) {
    /** One row per active path, in the order of the core. */
    val rows: ObservableList<StartTimesRow> = FXCollections.observableArrayList()

    /** Shows the dialog, once the read worked; on the JavaFX thread. */
    var onOpen: () -> Unit = {}

    fun open() = core.execute {
        val read = (runs.startTimes(caller) as? UseCaseResult.Success)?.value ?: return@execute
        val titles = (accounts.accounts(caller) as? UseCaseResult.Success)?.value?.accounts.orEmpty().associate { it.account.id to it.account.title }
        val severalAccounts = read.map { it.accountId }.distinct().size > 1
        fx.execute {
            rows.setAll(read.map { StartTimesRow(if (severalAccounts) "${it.directory} (${titles[it.accountId] ?: it.accountId.value})" else it.directory) })
            onOpen()
        }
    }
}

/** One C5 block of the dialog. */
class StartTimesRow(val title: String)
