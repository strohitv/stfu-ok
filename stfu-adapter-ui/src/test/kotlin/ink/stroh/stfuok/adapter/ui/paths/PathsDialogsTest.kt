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
}
