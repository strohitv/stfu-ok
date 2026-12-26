package ink.stroh.stfuok.adapter.ui.templatebin

import ink.stroh.stfuok.adapter.ui.account.FakeAccountPort
import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.inbound.AccountOverview
import ink.stroh.stfuok.core.port.inbound.AccountState
import ink.stroh.stfuok.core.port.inbound.BinnedTemplate
import javafx.stage.Stage
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** "Template-Papierkorb" (DEC Q237): the list, buttons enabled per selection, "Schließen". */
class TemplateBinDialogsTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val now = Executor { it.run() }
    private val accounts = FakeAccountPort().apply {
        overview = AccountOverview(listOf(AccountState(Account(AccountId("UC1"), channelId = "UC1", title = "S"), authorized = true)), null)
    }
    private val bin = FakeTemplateBinPort().apply { binned += BinnedTemplate(TemplateId(2), "Vlog", Instant.parse("2026-12-18T09:30:00Z")) }
    private val stages = mutableListOf<Stage>()
    private val controllers = mutableListOf<TemplateBinController>()
    private val dialogs = TemplateBinDialogs(
        FxmlViews(messages) { TemplateBinController().also { controllers += it } },
        messages,
        { TemplateBinModel(accounts, bin, messages, ZoneId.of("Europe/Berlin"), now, now) },
        confirm = { true },
        stages = { Stage().also { stages += it } },
    )

    @Test
    fun theBinListsRestoresAndCloses() {
        val states = FxThread.run {
            dialogs.open(null)
            val stage = stages.single()
            val controller = controllers.single()
            val opened = listOf(
                stage.title, "${controller.table.items.size}", "${controller.restoreButton.isDisable}", "${controller.deleteButton.isDisable}",
                "${controller.emptyButton.isDisable}",
            )
            controller.table.selectionModel.select(0)
            val selected = "${controller.restoreButton.isDisable}"
            controller.restoreButton.fire()
            controller.closeButton.fire()
            opened + selected + "${controller.emptyButton.isDisable}" + "${stage.isShowing}"
        }

        assertEquals(listOf("Template-Papierkorb", "1", "true", "true", "false", "false", "true", "false"), states)
        assertEquals(listOf("binned UC1", "restore 2", "binned UC1"), bin.calls)
    }

    /** KB3 tests 23 and 26: Enter "Wiederherstellen", Del "Endgültig löschen", Strg+L "Papierkorb leeren", Esc "Schließen". */
    @Test
    fun theKeysOfTheDialog() {
        val fired = FxThread.run {
            dialogs.open(null)
            controllers.single().table.selectionModel.select(0)
            ink.stroh.stfuok.adapter.ui.keys.KeyProbe.run {
                fired(
                    stages.single().scene, key(javafx.scene.input.KeyCode.ENTER, on = "table"), key(javafx.scene.input.KeyCode.DELETE),
                    shortcut(javafx.scene.input.KeyCode.L), key(javafx.scene.input.KeyCode.ESCAPE),
                )
            }.also { stages.single().hide() }
        }

        assertEquals(listOf("restoreButton", "deleteButton", "emptyButton", "closeButton"), fired)
    }
}
