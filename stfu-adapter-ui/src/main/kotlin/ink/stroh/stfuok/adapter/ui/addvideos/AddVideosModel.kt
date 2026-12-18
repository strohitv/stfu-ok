package ink.stroh.stfuok.adapter.ui.addvideos

import ink.stroh.stfuok.adapter.ui.components.PlaylistChoice
import ink.stroh.stfuok.adapter.ui.components.VideoDetailsModel
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.DraftId
import ink.stroh.stfuok.core.domain.NotificationSettings
import ink.stroh.stfuok.core.domain.VideoCategory
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.domain.VideoLanguage
import ink.stroh.stfuok.core.port.inbound.AccountPort
import ink.stroh.stfuok.core.port.inbound.ApplyTemplate
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CategoryLanguagePort
import ink.stroh.stfuok.core.port.inbound.ConfirmDraft
import ink.stroh.stfuok.core.port.inbound.ManualUploadPort
import ink.stroh.stfuok.core.port.inbound.PlaylistPort
import ink.stroh.stfuok.core.port.inbound.PrepareVideos
import ink.stroh.stfuok.core.port.inbound.TemplatePort
import ink.stroh.stfuok.core.port.inbound.TemplateSummary
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import ink.stroh.stfuok.core.port.inbound.VideoDraft
import javafx.beans.property.BooleanProperty
import javafx.beans.property.SimpleBooleanProperty
import javafx.beans.property.SimpleStringProperty
import javafx.beans.property.StringProperty
import javafx.collections.FXCollections
import javafx.collections.ObservableList
import java.time.ZoneId
import java.util.concurrent.Executor

/**
 * The add-videos dialog (old W3, DEC Q1, Q56-Q59, Q218-Q220, W1): drafts of the connected channel, prepared, edited,
 * re-templated and finally queued or discarded. The drafts and their edits stay here until "Hinzufügen". Port calls run
 * on [core] (DEC Q31h), the properties change on [fx] only.
 */
class AddVideosModel(
    private val accounts: AccountPort,
    private val manual: ManualUploadPort,
    private val templates: TemplatePort,
    private val catalog: CategoryLanguagePort,
    private val playlists: PlaylistPort,
    private val messages: UiMessages,
    zone: ZoneId,
    private val core: Executor,
    private val fx: Executor,
    private val caller: CallerContext = CallerContext.LOCAL_DESKTOP,
) {
    /** One line per draft: the file name (and a duplicate note). */
    val rows: ObservableList<DraftRow> = FXCollections.observableArrayList()

    /** True while the core prepares or re-templates (DEC Q218): the buttons are disabled. */
    val busy: BooleanProperty = SimpleBooleanProperty(false)
    val busyText: StringProperty = SimpleStringProperty("")

    /** Shows a German text; on the JavaFX thread. */
    var onError: (String) -> Unit = {}

    /** Closes the dialog; on the JavaFX thread. */
    var onClose: () -> Unit = {}

    /** The details editor of the focused row (F10a). */
    val editor = VideoDetailsModel(messages, zone)

    private val drafts = mutableListOf<VideoDraft>()

    /** The edited values of drafts that were shown, by draft (DEC W1). */
    private val edits = mutableMapOf<DraftId, Pair<VideoDetails, NotificationSettings>>()
    private var shown: DraftId? = null
    private var channel: AccountId? = null
    private var choices = Choices()

    /** What the editor offers, read once when the dialog opens. */
    private data class Choices(
        val categories: List<VideoCategory> = emptyList(),
        val languages: List<VideoLanguage> = emptyList(),
        val playlists: List<PlaylistChoice> = emptyList(),
        val mailLogin: Boolean = false,
        val templates: List<TemplateSummary> = emptyList(),
    )

    /** The channel's templates for "T" (old W4), without the binned ones. */
    val templateNames: List<String> get() = choices.templates.map { it.name }

    /** Reads the channel and the editor's choices; JavaFX thread. */
    fun open() = core.execute {
        val overview = (accounts.accounts(caller) as? UseCaseResult.Success)?.value
        val connected = overview?.accounts?.firstOrNull { it.authorized }?.account?.id
        val read = connected?.let { account ->
            Choices(
                (catalog.categories(caller, account) as? UseCaseResult.Success)?.value.orEmpty(),
                (catalog.languages(caller, account) as? UseCaseResult.Success)?.value.orEmpty(),
                (playlists.playlists(caller, account) as? UseCaseResult.Success)?.value.orEmpty().map { PlaylistChoice(it.id, it.title) },
                overview.mailLogin != null,
                (templates.list(caller, account) as? UseCaseResult.Success)?.value.orEmpty(),
            )
        } ?: Choices()
        fx.execute {
            channel = connected
            choices = read
        }
    }

    /** Shows the draft of row [index] in the editor; the shown one keeps its edits (DEC W1). JavaFX thread. */
    fun show(index: Int) {
        keepEdits()
        val draft = drafts.getOrNull(index) ?: return
        val (details, notifications) = edits[draft.id] ?: (draft.details to draft.notifications)
        editor.fill(details, notifications, choices.categories, choices.languages, choices.playlists, choices.mailLogin, newUpload = true)
        shown = draft.id
    }

    /** "T", "Einspielen" (old W4): the template at [templateIndex] replaces the selected drafts and their edits. JavaFX thread. */
    fun applyTemplate(selected: List<Int>, templateIndex: Int) {
        val template = choices.templates.getOrNull(templateIndex) ?: return
        val ids = selected.sorted().mapNotNull { drafts.getOrNull(it)?.id }
        if (ids.isEmpty()) return
        working()
        core.execute {
            val applied = (manual.applyTemplate(caller, ApplyTemplate(ids, template.id)) as? UseCaseResult.Success)?.value
            fx.execute {
                applied?.forEach(::replace)
                done()
            }
        }
    }

    private fun replace(draft: VideoDraft) {
        val index = drafts.indexOfFirst { it.id == draft.id }.takeIf { it >= 0 } ?: return
        drafts[index] = draft
        rows[index] = row(draft)
        edits.remove(draft.id)
        if (shown == draft.id) {
            shown = null
            show(index)
        }
    }

    /** "Hinzufügen": every draft in list order with its edits; success closes, a refusal keeps the dialog (DEC W1). */
    fun confirm() {
        keepEdits()
        val confirmed = drafts.map { draft ->
            val (details, notifications) = edits[draft.id] ?: (draft.details to draft.notifications)
            ConfirmDraft(draft.id, details, notifications)
        }
        working()
        core.execute {
            val result = manual.confirm(caller, confirmed)
            fx.execute {
                done()
                when (result) {
                    is UseCaseResult.Success -> {
                        drafts.clear()
                        rows.clear()
                        edits.clear()
                        shown = null
                        onClose()
                    }
                    is UseCaseResult.Failure -> onError(messages.text(result.error.message))
                }
            }
        }
    }

    /** "↑": each selected row one up, unless the row above is selected and cannot move. JavaFX thread. */
    fun moveUp(selected: List<Int>) {
        val moving = selected.toMutableSet()
        for (index in selected.sorted()) {
            if (index > 0 && index - 1 !in moving) {
                swap(index - 1, index)
                moving -= index
                moving += index - 1
            }
        }
    }

    /** "↓": each selected row one down, unless the row below is selected and cannot move. JavaFX thread. */
    fun moveDown(selected: List<Int>) {
        val moving = selected.toMutableSet()
        for (index in selected.sortedDescending()) {
            if (index < drafts.size - 1 && index + 1 !in moving) {
                swap(index, index + 1)
                moving -= index
                moving += index + 1
            }
        }
    }

    /** "-": the selected drafts are discarded, without their cleanup script (DEC Q56). JavaFX thread. */
    fun remove(selected: List<Int>) {
        val gone = selected.sorted().mapNotNull { drafts.getOrNull(it) }
        if (gone.isEmpty()) return
        val ids = gone.map { it.id }
        drafts.removeAll(gone)
        rows.removeAll { row -> ids.any { it.value == row.id } }
        ids.forEach { edits.remove(it) }
        if (shown in ids) shown = null
        core.execute { manual.discard(caller, ids) }
    }

    /** "Abbrechen" or closing: every draft left is discarded without asking (DEC Q220). JavaFX thread. */
    fun cancel() = clear()

    /** "x": every draft is discarded. JavaFX thread. */
    fun clear() = remove(drafts.indices.toList())

    private fun swap(first: Int, second: Int) {
        drafts[first] = drafts[second].also { drafts[second] = drafts[first] }
        rows[first] = rows[second].also { rows[second] = rows[first] }
    }

    private fun keepEdits() {
        shown?.let { edits[it] = editor.details() to editor.notificationSettings() }
    }

    /** "+": prepares [files] for the channel and appends the drafts. JavaFX thread. */
    fun add(files: List<String>) {
        val account = channel ?: return
        working()
        core.execute {
            val prepared = (manual.prepare(caller, PrepareVideos(account, files)) as? UseCaseResult.Success)?.value
            fx.execute {
                prepared?.let { append(it.drafts) }
                done()
                prepared?.missing?.takeIf { it.isNotEmpty() }?.let { onError(messages.text("addVideos.missing", it.joinToString("\n"))) }
            }
        }
    }

    private fun append(prepared: List<VideoDraft>) {
        drafts += prepared
        rows.addAll(prepared.map(::row))
    }

    /** The file name, with a note when it is already queued or uploaded (DEC Q219). */
    private fun row(draft: VideoDraft): DraftRow {
        val name = draft.videoFile.substringAfterLast('/').substringAfterLast('\\')
        val note = draft.duplicate?.let { " " + messages.text("addVideos.duplicate.${it.name}") }.orEmpty()
        return DraftRow(draft.id.value, name + note)
    }

    private fun working() {
        busy.set(true)
        busyText.set(messages.text("addVideos.preparing"))
    }

    private fun done() {
        busy.set(false)
        busyText.set("")
    }
}

/** One line of the draft list. */
data class DraftRow(val id: Long, val text: String)
