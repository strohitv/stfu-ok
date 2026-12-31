package ink.stroh.stfuok.adapter.ui.editvideo

import ink.stroh.stfuok.adapter.ui.account.FakeAccountPort
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.playlists.FakePlaylistPort
import ink.stroh.stfuok.adapter.ui.queue.FakeQueuePort
import ink.stroh.stfuok.adapter.ui.templates.FakeCatalog
import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.NotificationSettings
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.inbound.AccountOverview
import ink.stroh.stfuok.core.port.inbound.AccountState
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.QueueEntryView
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import java.time.ZoneId
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** "Hochzuladendes Video bearbeiten" (old W5, DEC W2). Port calls on the core executor, properties on the JavaFX one. */
class EditVideoModelTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private var where = "test"
    private fun marking(name: String) = Executor { task -> val before = where; where = name; task.run(); where = before }
    private val accounts = FakeAccountPort { where == "core" }.apply {
        overview = AccountOverview(listOf(AccountState(Account(AccountId("UC1"), channelId = "UC1", title = "S"), authorized = true)), null)
    }
    private val queue = FakeQueuePort { where == "core" }
    private val model = EditVideoModel(accounts, queue, FakeCatalog { where == "core" }, FakePlaylistPort { where == "core" }, messages, ZoneId.of("Europe/Berlin"), marking("core"), marking("fx"))
    private val reported = mutableListOf<String>()

    init {
        model.onOpen = { reported += "$where open" }
        model.onClose = { reported += "$where close" }
        model.onError = { reported += "$where $it" }
    }

    private fun put(uploaded: Boolean) {
        queue.entries[1] = QueueEntryView(
            QueueEntryId(1), 4, AccountId("UC1"), null, "/videos/a.mp4", JobState.NOT_STARTED, false,
            VideoDetails(title = "Folge 1"), notifications = NotificationSettings(mailReceiver = "a@b.de"), videoUploaded = uploaded,
        )
    }

    /** DEC W2: the entry fills the editor; the insert-only options only while the video is not uploaded; "Übernehmen" sends the read version. */
    @Test
    fun theEntryIsEditedWithTheVersionReadAtOpening() {
        put(uploaded = false)
        model.open(1)
        val insertOptions = model.editor.newUpload.get()
        model.editor.title.set("Folge 2")

        model.apply()

        assertEquals(true, insertOptions)
        assertEquals(listOf("entry 1", "editDetails 1 4 Folge 2 a@b.de"), queue.calls.filter { it.startsWith("entry") || it.startsWith("editDetails") })
        assertEquals(listOf("fx open", "fx close"), reported)
    }

    /** DEC W2: an uploaded video hides the insert-only options; a refusal shows its text and keeps the dialog. */
    @Test
    fun anUploadedVideoHidesTheInsertOptionsAndARefusalStays() {
        put(uploaded = true)
        model.open(1)
        val refusal = UseCaseError(ErrorCode.VERSION_CONFLICT, listOf("4", "5"))
        queue.editRefusal = refusal

        model.apply()

        assertEquals(false, model.editor.newUpload.get())
        assertEquals(listOf("fx open", "fx ${messages.text(refusal.message)}"), reported)
    }
}
