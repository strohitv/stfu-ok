package ink.stroh.stfuok.adapter.ui.addvideos

import ink.stroh.stfuok.adapter.ui.account.FakeAccountPort
import ink.stroh.stfuok.adapter.ui.archive.VideoFiles
import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.playlists.FakePlaylistPort
import ink.stroh.stfuok.adapter.ui.templates.FakeCatalog
import ink.stroh.stfuok.adapter.ui.templates.FakeTemplatePort
import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.inbound.AccountOverview
import ink.stroh.stfuok.core.port.inbound.AccountState
import javafx.stage.Modality
import javafx.stage.Stage
import java.time.ZoneId
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** The add-videos dialog (old W3, W4, DEC W1): window-modal, its buttons and the template choice. */
class AddVideosDialogsTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val now = Executor { it.run() }
    private val accounts = FakeAccountPort().apply {
        overview = AccountOverview(listOf(AccountState(Account(AccountId("UC1"), channelId = "UC1", title = "S"), authorized = true)), null)
    }
    private val manual = FakeManualUploadPort()
    private val templates = FakeTemplatePort().apply { this.templates += Template(TemplateId(5), AccountId("UC1"), name = "LP") }
    private val stages = mutableListOf<Stage>()
    private val controllers = mutableListOf<AddVideosController>()
    private val asked = mutableListOf<String>()
    private val files = VideoFiles { _, title, allFiles -> asked += "$title | $allFiles"; listOf("/videos/a.mp4", "/videos/b.mp4") }
    private val dialogs = AddVideosDialogs(
        FxmlViews(messages) { AddVideosController().also { controllers += it } },
        messages,
        { AddVideosModel(accounts, manual, templates, FakeCatalog(), FakePlaylistPort(), messages, ZoneId.of("Europe/Berlin"), now, now) },
        files,
        chooseTemplate = { _, names, chosen -> asked += "templates $names"; chosen(0) },
        showError = {},
        stages = { Stage().also { stages += it } },
    )

    @Test
    fun theDialogAddsTemplatesAndConfirmsOrDiscards() {
        val states = FxThread.run {
            dialogs.open(null)
            val stage = stages.single()
            val controller = controllers.single()
            val opened = listOf(stage.title, "${stage.modality}", "${stage.isShowing}")
            controller.addButton.fire()
            controller.list.selectionModel.select(1)
            controller.templateButton.fire()
            val rows = controller.list.items.map { it.text } + controller.editor.title.text
            controller.confirmButton.fire()
            val afterConfirm = stage.isShowing
            dialogs.open(null)
            controllers.last().addButton.fire()
            controllers.last().cancelButton.fire()
            opened + rows + listOf("$afterConfirm", "${stages.last().isShowing}")
        }

        assertEquals(
            listOf("Videos in die Warteschlange einreihen", "${Modality.WINDOW_MODAL}", "true", "a.mp4", "b.mp4", "5:b.mp4", "false", "false"),
            states,
        )
        assertEquals(
            listOf("Bitte die Videos zum Hinzufügen auswählen. | Alle Dateien", "templates [LP]", "Bitte die Videos zum Hinzufügen auswählen. | Alle Dateien"),
            asked,
        )
        assertEquals(
            listOf(
                "prepare UC1 [/videos/a.mp4, /videos/b.mp4]", "applyTemplate [2] 5", "confirm 1=a.mp4, 2=5:b.mp4",
                "prepare UC1 [/videos/a.mp4, /videos/b.mp4]", "discard [3, 4]",
            ),
            manual.calls,
        )
    }

    /** KB3 tests 21 and 26: the list keys on "+", "↑", "↓", "-", "x", Strg+T "T", Enter and Strg+S "Hinzufügen", Esc "Abbrechen". */
    @Test
    fun theKeysOfTheDialog() {
        val fired = FxThread.run {
            dialogs.open(null)
            val controller = controllers.single()
            controller.addButton.fire()
            controller.addButton.fire()
            controller.list.selectionModel.select(1)
            ink.stroh.stfuok.adapter.ui.keys.KeyProbe.run {
                fired(
                    stages.single().scene, shortcut(javafx.scene.input.KeyCode.N), shortcut(javafx.scene.input.KeyCode.UP),
                    shortcut(javafx.scene.input.KeyCode.DOWN), key(javafx.scene.input.KeyCode.DELETE), shortcut(javafx.scene.input.KeyCode.L),
                    shortcut(javafx.scene.input.KeyCode.T), key(javafx.scene.input.KeyCode.ENTER), shortcut(javafx.scene.input.KeyCode.S),
                    key(javafx.scene.input.KeyCode.ESCAPE),
                )
            }.also { stages.single().hide() }
        }

        assertEquals(
            listOf("addButton", "upButton", "downButton", "removeButton", "clearButton", "templateButton", "confirmButton", "confirmButton", "cancelButton"),
            fired,
        )
    }
}
