package ink.stroh.stfuok.adapter.ui.editvideo

import ink.stroh.stfuok.adapter.ui.components.PlaylistChoice
import ink.stroh.stfuok.adapter.ui.components.VideoDetailsModel
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.port.inbound.AccountPort
import ink.stroh.stfuok.core.port.inbound.CallerContext
import ink.stroh.stfuok.core.port.inbound.CategoryLanguagePort
import ink.stroh.stfuok.core.port.inbound.EditDetails
import ink.stroh.stfuok.core.port.inbound.PlaylistPort
import ink.stroh.stfuok.core.port.inbound.QueuePort
import ink.stroh.stfuok.core.port.inbound.UseCaseResult
import java.time.ZoneId
import java.util.concurrent.Executor

/**
 * "Hochzuladendes Video bearbeiten" (old W5, DEC W2): the details editor on one queue entry; "Übernehmen" sends the
 * edited details and notifications with the version read when the dialog opened. Port calls run on [core], the
 * properties change on [fx] only.
 */
class EditVideoModel(
    private val accounts: AccountPort,
    private val queue: QueuePort,
    private val catalog: CategoryLanguagePort,
    private val playlists: PlaylistPort,
    private val messages: UiMessages,
    zone: ZoneId,
    private val core: Executor,
    private val fx: Executor,
    private val caller: CallerContext = CallerContext.LOCAL_DESKTOP,
) {
    val editor = VideoDetailsModel(messages, zone)

    /** Shows the dialog once the entry is read; on the JavaFX thread. */
    var onOpen: () -> Unit = {}

    /** Closes the dialog; on the JavaFX thread. */
    var onClose: () -> Unit = {}

    /** Shows a German text; on the JavaFX thread. */
    var onError: (String) -> Unit = {}

    private var entryId: QueueEntryId? = null
    private var version = 0L

    /** Reads the entry and the editor's choices of its channel, then fills the editor. */
    fun open(id: Long) = core.execute {
        val entry = when (val read = queue.entry(caller, QueueEntryId(id))) {
            is UseCaseResult.Failure -> return@execute fx.execute { onError(messages.text(read.error.message)) }
            is UseCaseResult.Success -> read.value
        }
        val account = entry.accountId
        val categories = (catalog.categories(caller, account) as? UseCaseResult.Success)?.value.orEmpty()
        val languages = (catalog.languages(caller, account) as? UseCaseResult.Success)?.value.orEmpty()
        val lists = (playlists.playlists(caller, account) as? UseCaseResult.Success)?.value.orEmpty().map { PlaylistChoice(it.id, it.title) }
        val mailLogin = (accounts.accounts(caller) as? UseCaseResult.Success)?.value?.mailLogin != null
        fx.execute {
            entryId = entry.id
            version = entry.version
            editor.fill(entry.details, entry.notifications, categories, languages, lists, mailLogin, newUpload = !entry.videoUploaded)
            onOpen()
        }
    }

    /** "Übernehmen": success closes, a refusal shows its text and keeps the dialog (DEC W2). JavaFX thread. */
    fun apply() {
        val id = entryId ?: return
        val command = EditDetails(id, version, editor.details(), editor.notificationSettings())
        core.execute {
            val result = queue.editDetails(caller, command)
            fx.execute {
                when (result) {
                    is UseCaseResult.Success -> onClose()
                    is UseCaseResult.Failure -> onError(messages.text(result.error.message))
                }
            }
        }
    }
}
