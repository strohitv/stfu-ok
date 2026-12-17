package ink.stroh.stfuok.adapter.ui.paths

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.RunState
import ink.stroh.stfuok.core.domain.SearchOrder
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.inbound.AccountPort
import ink.stroh.stfuok.core.port.inbound.AddWatchPath
import ink.stroh.stfuok.core.port.inbound.AutoUploaderPort
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.MarkAllAsUploaded
import ink.stroh.stfuok.core.port.inbound.MoveDirection
import ink.stroh.stfuok.core.port.inbound.MoveWatchPath
import ink.stroh.stfuok.core.port.inbound.RunControlPort
import ink.stroh.stfuok.core.port.inbound.TemplatePort
import ink.stroh.stfuok.core.port.inbound.UpdateWatchPath
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.inbound.WatchPathPort
import ink.stroh.stfuok.core.port.inbound.WatchPathView
import javafx.beans.property.BooleanProperty
import javafx.beans.property.IntegerProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleIntegerProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import java.util.concurrent.Executor

/**
 * The dialog "Pfade bearbeiten" (DEC Q161, T6): the connected channel's directories, one edited at a time with
 * "Speichern" / "Abbrechen". Choices are texts and indexes, so the controller needs no core types. Port calls run on
 * [core] (DEC Q31h), the properties change on [fx] only.
 */
class PathEditModel(
    private val accounts: AccountPort,
    private val watchPaths: WatchPathPort,
    private val templates: TemplatePort,
    private val autoUploader: AutoUploaderPort,
    private val runs: RunControlPort,
    private val presenter: WatchPathPresenter,
    private val messages: UiMessages,
    private val core: Executor,
    private val fx: Executor,
    private val caller: CallerContext = CallerContext.LOCAL_DESKTOP,
) {
    /** The directories in their order. */
    val entries: ObservableList<String> = FXCollections.observableArrayList()
    val selected: IntegerProperty = SimpleIntegerProperty(-1)

    /** "Leeres Standardtemplate" first, then the account's templates (DEC Q164, T4). */
    val templateChoices: ObservableList<String> = FXCollections.observableArrayList()

    /** The eight search orders of the old dialog (DEC T5). */
    val orderChoices: List<String> = SearchOrder.entries.map(presenter::orderText)

    /** "↑" and "↓" are offered except at the ends (like DEC N5). */
    val canMoveUp: BooleanProperty = SimpleBooleanProperty(false)
    val canMoveDown: BooleanProperty = SimpleBooleanProperty(false)

    /** True while the AutoUploader runs: changes count from its next start (DEC Q158). */
    val runActive: BooleanProperty = SimpleBooleanProperty(false)

    /** True while a directory is selected. */
    val editable: BooleanProperty = SimpleBooleanProperty(false)
    val directory: StringProperty = SimpleStringProperty("")
    val filter: StringProperty = SimpleStringProperty("")
    val template: IntegerProperty = SimpleIntegerProperty(0)
    val inactive: BooleanProperty = SimpleBooleanProperty(false)
    val recursive: BooleanProperty = SimpleBooleanProperty(false)
    val hidden: BooleanProperty = SimpleBooleanProperty(false)
    val order: IntegerProperty = SimpleIntegerProperty(0)
    val move: BooleanProperty = SimpleBooleanProperty(false)
    val moveTarget: StringProperty = SimpleStringProperty("")

    /** Shows title and text of an information; on the JavaFX thread. */
    var onInfo: (String, String) -> Unit = { _, _ -> }

    /** Shows a German error text; on the JavaFX thread. */
    var onError: (String) -> Unit = {}

    /** Shows the dialog, once the first read worked; on the JavaFX thread. */
    var onOpen: () -> Unit = {}

    /** JavaFX thread only. */
    private var paths: List<WatchPathView> = emptyList()
    private var templateIds: List<TemplateId> = listOf(Template.EMPTY_ID)
    private var channel: AccountId? = null

    fun open() = core.execute {
        val connected = (accounts.accounts(caller) as? UseCaseResult.Success)?.value?.accounts?.firstOrNull { it.authorized }?.account?.id
            ?: return@execute
        val read = readPaths(connected) ?: return@execute
        val listed = (templates.list(caller, connected) as? UseCaseResult.Success)?.value.orEmpty()
        val binned = binnedTemplatesOf(read, listed, templates, caller)
        val running = (runs.status(caller) as? UseCaseResult.Success)?.value?.state in setOf(RunState.AUTO_UPLOADER, RunState.WATCHING)
        fx.execute {
            runActive.set(running)
            channel = connected
            templateIds = listOf(Template.EMPTY_ID) + listed.map { it.id } + binned.map { it.id }
            templateChoices.setAll(listOf(messages.text("paths.template.empty")) + listed.map { it.name } + binned.map { presenter.binnedName(it.name) })
            show(read)
            onOpen()
        }
    }

    /** Fills the edit box with the directory at [index] (DEC T6). */
    fun select(index: Int) {
        selected.set(index)
        val path = paths.getOrNull(index)
        editable.set(path != null)
        canMoveUp.set(path != null && index > 0)
        canMoveDown.set(path != null && index < paths.size - 1)
        if (path == null) return
        directory.set(path.directory)
        filter.set(path.filterPatterns)
        template.set(templateIds.indexOf(path.templateId).coerceAtLeast(0))
        inactive.set(path.inactive)
        recursive.set(path.recursive)
        hidden.set(path.includeHidden)
        order.set(path.searchOrder.ordinal)
        move.set(path.moveAfterUpload)
        moveTarget.set(path.moveTarget ?: "")
    }

    /** "Speichern" (DEC T6): sends every setting; on success reads again and keeps the selection, else shows the error. */
    fun save() {
        val index = selected.get()
        val path = paths.getOrNull(index) ?: return
        val command = UpdateWatchPath(
            path.id, directory.get(), templateIds.getOrElse(template.get()) { Template.EMPTY_ID }, filter.get(),
            recursive = recursive.get(), includeHidden = hidden.get(), inactive = inactive.get(),
            searchOrder = SearchOrder.entries.getOrElse(order.get()) { SearchOrder.NAME_ASCENDING }, moveAfterUpload = move.get(),
            moveTarget = moveTarget.get(),
        )
        change({ watchPaths.update(caller, command) }) { index }
    }

    /** Runs [call] on the core executor; on success reads again and selects [selectAfter] of the new list, else shows the error. */
    private fun change(call: () -> UseCaseResult<*>, selectAfter: (List<WatchPathView>) -> Int) {
        val account = channel ?: return
        core.execute {
            when (val result = call()) {
                is UseCaseResult.Failure -> fx.execute { onError(messages.text(result.error.message)) }
                is UseCaseResult.Success -> readPaths(account)?.let { read -> fx.execute { show(read); select(selectAfter(read)) } }
            }
        }
    }

    /** "+" (DEC T6, Q164): adds the [chosen] directory with the empty default template and selects it; null adds nothing. */
    fun add(chosen: String?) {
        val account = channel ?: return
        if (chosen == null) return
        change({ watchPaths.add(caller, AddWatchPath(account, chosen, Template.EMPTY_ID)) }) { read -> read.indexOfFirst { it.directory == chosen } }
    }

    /** "↑" (DEC Q157): the selection follows the directory. */
    fun moveUp() = moveSelected(MoveDirection.UP, -1)

    /** "↓" (DEC Q157). */
    fun moveDown() = moveSelected(MoveDirection.DOWN, 1)

    private fun moveSelected(direction: MoveDirection, step: Int) {
        val index = selected.get()
        val path = paths.getOrNull(index) ?: return
        change({ watchPaths.move(caller, MoveWatchPath(path.id, direction)) }) { index + step }
    }

    /** "-" (DEC T6): removes the selected directory without asking, as the old dialog did. */
    fun remove() {
        val path = paths.getOrNull(selected.get()) ?: return
        change({ watchPaths.remove(caller, path.id) }) { -1 }
    }

    /** "x" (DEC Q161): removes every directory of the channel; the view asks first. */
    fun removeAll() {
        val account = channel ?: return
        change({ watchPaths.removeAll(caller, account) }) { -1 }
    }

    /** "Alle Videos als hochgeladen markieren" (DEC Q24f, Q29h) for the selected directory, with the old information. */
    fun markAllAsUploaded() {
        val path = paths.getOrNull(selected.get()) ?: return
        core.execute {
            when (val result = autoUploader.markAllAsUploaded(caller, MarkAllAsUploaded(path.id))) {
                is UseCaseResult.Failure -> fx.execute { onError(messages.text(result.error.message)) }
                is UseCaseResult.Success -> fx.execute { onInfo(messages.text("paths.markedAll.title"), messages.text("paths.markedAll.text")) }
            }
        }
    }

    /** "Abbrechen" (DEC T6): the stored settings of the selected directory again. */
    fun cancel() = select(selected.get())

    /** On the core executor. */
    private fun readPaths(account: AccountId): List<WatchPathView>? = (watchPaths.list(caller, account) as? UseCaseResult.Success)?.value

    private fun show(read: List<WatchPathView>) {
        paths = read
        entries.setAll(read.map { it.directory })
    }
}
