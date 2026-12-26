package ink.stroh.stfuok.adapter.ui.editvideo

import ink.stroh.stfuok.adapter.ui.account.FakeAccountPort
import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.playlists.FakePlaylistPort
import ink.stroh.stfuok.adapter.ui.queue.FakeQueuePort
import ink.stroh.stfuok.adapter.ui.templates.FakeCatalog
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.JobState
import ink.stroh.stfuok.core.domain.QueueEntryId
import ink.stroh.stfuok.core.domain.VideoDetails
import ink.stroh.stfuok.core.port.inbound.QueueEntryView
import javafx.stage.Modality
import javafx.stage.Stage
import java.time.ZoneId
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** "Hochzuladendes Video bearbeiten" (old W5, DEC W2): window-modal, "Übernehmen" saves and closes, "Abbrechen" closes. */
class EditVideoDialogsTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val now = Executor { it.run() }
    private val queue = FakeQueuePort().apply {
        entries[1] = QueueEntryView(QueueEntryId(1), 4, AccountId("UC1"), null, "/videos/a.mp4", JobState.NOT_STARTED, false, VideoDetails(title = "Folge 1"))
    }
    private val stages = mutableListOf<Stage>()
    private val controllers = mutableListOf<EditVideoController>()
    private val dialogs = EditVideoDialogs(
        FxmlViews(messages) { EditVideoController().also { controllers += it } },
        messages,
        { EditVideoModel(FakeAccountPort(), queue, FakeCatalog(), FakePlaylistPort(), messages, ZoneId.of("Europe/Berlin"), now, now) },
        showError = {},
        stages = { Stage().also { stages += it } },
    )

    @Test
    fun applySavesAndClosesAndCancelCloses() {
        val states = FxThread.run {
            dialogs.open(null, 1)
            val stage = stages.single()
            val controller = controllers.single()
            val opened = listOf(stage.title, "${stage.modality}", "${stage.isShowing}", controller.editor.title.text)
            controller.editor.title.text = "Folge 2"
            controller.applyButton.fire()
            val afterApply = stage.isShowing
            dialogs.open(null, 1)
            controllers.last().cancelButton.fire()
            opened + listOf("$afterApply", "${stages.last().isShowing}")
        }

        assertEquals(listOf("Hochzuladendes Video bearbeiten", "${Modality.WINDOW_MODAL}", "true", "Folge 1", "false", "false"), states)
        assertEquals(listOf("editDetails 1 4 Folge 2 "), queue.calls.filter { it.startsWith("editDetails") })
    }

    /** KB3 tests 10 and 16: Strg+O the thumbnail, Strg+PageDown/PageUp the tabs, Strg+S also from the description, Enter not there, Esc. */
    @Test
    fun theKeysOfTheDialog() {
        val steps = FxThread.run {
            dialogs.open(null, 1)
            val scene = stages.single().scene
            val tabs = controllers.single().editor.tabs
            ink.stroh.stfuok.adapter.ui.keys.KeyProbe.run {
                val keys = fired(scene, shortcut(javafx.scene.input.KeyCode.O), shortcut(javafx.scene.input.KeyCode.PAGE_DOWN))
                val next = tabs.selectionModel.selectedItem.text
                val back = fired(scene, shortcut(javafx.scene.input.KeyCode.PAGE_UP))
                val first = tabs.selectionModel.selectedItem.text
                val rest = fired(
                    scene,
                    shortcut(javafx.scene.input.KeyCode.S, on = "description"), key(javafx.scene.input.KeyCode.ENTER, on = "description"),
                    key(javafx.scene.input.KeyCode.ENTER, on = "title"), key(javafx.scene.input.KeyCode.ESCAPE), key(javafx.scene.input.KeyCode.ESCAPE),
                )
                keys + next + back + first + rest
            }.also { stages.single().hide() }
        }

        assertEquals(
            // The first Esc leaves the title field (DEC Q261 a), the second cancels.
            listOf("chooseThumbnail", "-", "Benachrichtigungen", "-", "Allgemeine Daten", "applyButton", "-", "applyButton", "-", "cancelButton"),
            steps,
        )
    }
}
