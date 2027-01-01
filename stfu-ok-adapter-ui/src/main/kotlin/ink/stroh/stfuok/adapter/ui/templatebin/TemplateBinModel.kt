package ink.stroh.stfuok.adapter.ui.templatebin

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.inbound.AccountPort
import ink.stroh.stfuok.core.port.inbound.BinnedTemplate
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.TemplateBinPort
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.Executor

/**
 * "Template-Papierkorb" (owner request, DEC Q175, Q237, Q238, Z4): the connected channel's binned templates with
 * "Wiederherstellen", "Endgültig löschen" and "Papierkorb leeren"; deleting asks first. Port calls run on [core], the
 * rows change on [fx] only.
 */
class TemplateBinModel(
    private val accounts: AccountPort,
    private val bin: TemplateBinPort,
    private val messages: UiMessages,
    zone: ZoneId,
    private val core: Executor,
    private val fx: Executor,
    private val caller: CallerContext = CallerContext.LOCAL_DESKTOP,
) {
    /** Name and "Entfernt am", the newest removal first. */
    val rows: ObservableList<BinRow> = FXCollections.observableArrayList()

    /** Asks a question; true for "Ja". On the JavaFX thread. */
    var confirm: (String) -> Boolean = { false }

    /** Shows a German error text; on the JavaFX thread. */
    var onError: (String) -> Unit = {}

    private val removed = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(zone)
    private var channel: AccountId? = null
    private var listed: List<BinnedTemplate> = emptyList()

    fun open() = core.execute {
        channel = (accounts.accounts(caller) as? UseCaseResult.Success)?.value?.accounts?.firstOrNull { it.authorized }?.account?.id
        read()
    }

    /** "Wiederherstellen". JavaFX thread. */
    fun restore(index: Int) {
        val template = listed.getOrNull(index) ?: return
        change { bin.restore(caller, template.id) }
    }

    /** "Endgültig löschen" after the question (DEC Q238). JavaFX thread. */
    fun deleteForever(index: Int) {
        val template = listed.getOrNull(index) ?: return
        if (!confirm(messages.text("templateBin.deleteQuestion", template.name))) return
        change { bin.deleteForever(caller, template.id) }
    }

    /** "Papierkorb leeren" after the question (DEC Q238). JavaFX thread. */
    fun emptyBin() {
        val account = channel ?: return
        if (!confirm(messages.text("templateBin.emptyQuestion"))) return
        change { bin.emptyBin(caller, account) }
    }

    private fun change(command: () -> UseCaseResult<*>) = core.execute {
        when (val result = command()) {
            is UseCaseResult.Success -> read()
            is UseCaseResult.Failure -> fx.execute { onError(messages.text(result.error.message)) }
        }
    }

    /** On the core executor. */
    private fun read() {
        val account = channel ?: return
        val read = (bin.binned(caller, account) as? UseCaseResult.Success)?.value ?: return
        fx.execute {
            listed = read
            rows.setAll(read.map { BinRow(it.name, removed.format(it.removedAt)) })
        }
    }
}

/** One line of the bin: the name and when it was removed. */
data class BinRow(val name: String, val removed: String)
