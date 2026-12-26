package ink.stroh.stfuok.adapter.ui.paths

import ink.stroh.stfuok.adapter.ui.account.FakeAccountPort
import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.inbound.AccountOverview
import ink.stroh.stfuok.core.port.inbound.AccountState
import javafx.stage.Modality
import javafx.stage.Stage
import java.time.ZoneOffset
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** The dialog "Pfade bearbeiten" as a window (DEC Q161, T6). */
class PathsDialogsTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val now = Executor { it.run() }
    private val accounts = FakeAccountPort().apply {
        overview = AccountOverview(listOf(AccountState(Account(AccountId("UC1"), channelId = "UC1", title = "S"), authorized = true)), null)
    }
    private val ports = FakePathPorts()
    private val stages = mutableListOf<Stage>()
    private val dialogs = PathsDialogs(
        FxmlViews(messages) { PathsDialogController() },
        messages,
        {
            PathEditModel(
                accounts, ports, FakeTemplatePort(ports.calls), ports, FakeRunControlPort(), WatchPathPresenter(messages, ZoneOffset.UTC),
                messages, now, now,
            )
        },
        directories = { _, _ -> null },
        stages = { Stage().also { stages += it } },
    )

    @Test
    fun theDialogOpensModalWithItsTitle() {
        val opened = FxThread.run {
            dialogs.open(null)
            stages.single().let { listOf(it.title, it.isShowing, it.modality) }.also { stages.single().hide() }
        }

        assertEquals(listOf("Pfade bearbeiten", true, Modality.WINDOW_MODAL), opened)
    }

    /** KB3 tests 22 and 26: the list keys, Strg+O "Pfad wählen", Enter and Strg+S "Speichern", Esc "Abbrechen"; Del in the path field deletes text only. */
    @Test
    fun theKeysOfTheDialog() {
        var chosen = 0
        val choosing = PathsDialogs(
            FxmlViews(messages) { PathsDialogController() },
            messages,
            {
                PathEditModel(
                    accounts, ports, FakeTemplatePort(ports.calls), ports, FakeRunControlPort(), WatchPathPresenter(messages, ZoneOffset.UTC),
                    messages, now, now,
                )
            },
            directories = { _, _ -> "/videos/${++chosen}" },
            stages = { Stage().also { stages += it } },
        )
        val steps = FxThread.run {
            choosing.open(null)
            val scene = stages.single().scene
            val add = scene.lookup("#addButton") as javafx.scene.control.Button
            repeat(3) { add.fire() }
            @Suppress("UNCHECKED_CAST")
            (scene.lookup("#list") as javafx.scene.control.ListView<String>).selectionModel.select(1)
            val field = scene.lookup("#directory") as javafx.scene.control.TextField
            field.text = "/videos"
            ink.stroh.stfuok.adapter.ui.keys.KeyProbe.run {
                val list = fired(
                    scene, shortcut(javafx.scene.input.KeyCode.N, on = "list"), shortcut(javafx.scene.input.KeyCode.UP), shortcut(javafx.scene.input.KeyCode.DOWN),
                    key(javafx.scene.input.KeyCode.DELETE), shortcut(javafx.scene.input.KeyCode.L), shortcut(javafx.scene.input.KeyCode.O),
                    key(javafx.scene.input.KeyCode.ENTER), shortcut(javafx.scene.input.KeyCode.S), key(javafx.scene.input.KeyCode.ESCAPE),
                )
                field.requestFocus()
                field.positionCaret(0)
                list + fired(scene, key(javafx.scene.input.KeyCode.DELETE)) + field.text
            }.also { stages.single().hide() }
        }

        assertEquals(
            listOf("addButton", "upButton", "downButton", "removeButton", "removeAllButton", "Pfad wählen", "Speichern", "Speichern", "Abbrechen", "-", "videos"),
            steps,
        )
    }
}
