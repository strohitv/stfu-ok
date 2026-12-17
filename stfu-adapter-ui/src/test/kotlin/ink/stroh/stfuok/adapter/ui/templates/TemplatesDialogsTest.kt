package ink.stroh.stfuok.adapter.ui.templates

import ink.stroh.stfuok.adapter.ui.account.FakeAccountPort
import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.Template
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.port.inbound.AccountOverview
import ink.stroh.stfuok.core.port.inbound.AccountState
import javafx.event.Event
import javafx.stage.Modality
import javafx.stage.Stage
import javafx.stage.WindowEvent
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** The window "Templates bearbeiten" (DEC Q171): modal, and closing with unsaved changes asks first. */
class TemplatesDialogsTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val now = Executor { it.run() }
    private val accounts = FakeAccountPort().apply {
        overview = AccountOverview(listOf(AccountState(Account(AccountId("UC1"), channelId = "UC1", title = "S"), authorized = true)), null)
    }
    private val templates = FakeTemplatePort().apply { templates += Template(TemplateId(1), AccountId("UC1"), name = "LP") }
    private val model = TemplateEditModel(accounts, templates, FakeCatalog(), ink.stroh.stfuok.adapter.ui.playlists.FakePlaylistPort(), messages, now, now)
    private val stages = mutableListOf<Stage>()
    private val questions = mutableListOf<String>()
    private var answer = false
    private val dialogs = TemplatesDialogs(
        FxmlViews(messages) { TemplatesController() },
        messages,
        { model },
        files = { _, _, _ -> null },
        ask = { null },
        confirm = { questions += it; answer },
        stages = { Stage().also { stages += it } },
    )

    private fun requestClose(stage: Stage) = Event.fireEvent(stage, WindowEvent(stage, WindowEvent.WINDOW_CLOSE_REQUEST))

    @Test
    fun theWindowOpensModalAndAsksBeforeClosingOverUnsavedChanges() {
        val states = FxThread.run {
            dialogs.open(null)
            val stage = stages.single()
            val opened = listOf(stage.title, "${stage.isShowing}", "${stage.modality}")
            model.select(0)
            model.title.set("anders")
            requestClose(stage)
            val kept = stage.isShowing
            answer = true
            requestClose(stage)
            opened + listOf("$kept", "${stage.isShowing}")
        }

        assertEquals(listOf("Templates bearbeiten", "true", "${Modality.WINDOW_MODAL}", "true", "false"), states)
        assertEquals(List(2) { "Es gibt ungespeicherte Änderungen. Sollen sie verworfen werden?" }, questions)
    }
}
