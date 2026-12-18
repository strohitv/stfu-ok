package ink.stroh.stfuok.adapter.ui.addvideos

import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.inbound.AccountPort
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CategoryLanguagePort
import ink.stroh.stfuok.core.port.inbound.ManualUploadPort
import ink.stroh.stfuok.core.port.inbound.PlaylistPort
import ink.stroh.stfuok.core.port.inbound.PrepareVideos
import ink.stroh.stfuok.core.port.inbound.TemplatePort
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

    private val drafts = mutableListOf<VideoDraft>()
    private var channel: AccountId? = null

    /** Reads the channel; JavaFX thread. */
    fun open() = core.execute {
        val connected = (accounts.accounts(caller) as? UseCaseResult.Success)?.value?.accounts?.firstOrNull { it.authorized }?.account?.id
        fx.execute { channel = connected }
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
