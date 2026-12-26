package ink.stroh.stfuok.adapter.ui.playlists

import ink.stroh.stfuok.adapter.ui.account.FakeAccountPort
import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.Playlist
import ink.stroh.stfuok.core.port.inbound.AccountOverview
import ink.stroh.stfuok.core.port.inbound.AccountState
import javafx.stage.Modality
import javafx.stage.Stage
import java.time.ZoneId
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** The dialog "Playlists verwalten" (old W11, DEC Q193): modal, the list, and "Playlists aktualisieren!". */
class PlaylistsDialogsTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val now = Executor { it.run() }
    private val channel = AccountId("UC1")
    private val accounts = FakeAccountPort().apply {
        overview = AccountOverview(listOf(AccountState(Account(channel, channelId = "UC1", title = "S"), authorized = true)), null)
    }
    private val playlists = FakePlaylistPort().apply {
        cached[channel] = listOf(Playlist("PL1", "Let's Play", null))
        fromYouTube = listOf(Playlist("PL1", "Let's Play", null), Playlist("PL2", "Neu", null))
    }
    private val stages = mutableListOf<Stage>()
    private val controllers = mutableListOf<PlaylistsController>()
    private val dialogs = PlaylistsDialogs(
        FxmlViews(messages) { PlaylistsController().also { controllers += it } },
        messages,
        { PlaylistsModel(accounts, playlists, messages, ZoneId.of("Europe/Berlin"), now, now) },
        showError = {},
        stages = { Stage().also { stages += it } },
    )

    @Test
    fun theDialogListsThePlaylistsAndRefreshes() {
        val shown = FxThread.run {
            dialogs.open(null)
            val stage = stages.single()
            val c = controllers.single()
            val before = listOf(stage.title, "${stage.modality}", "${stage.isShowing}", c.table.columns.map { it.text }, c.table.items.map { it.title })
            c.refreshButton.fire()
            before + listOf(c.table.items.map { it.title }, c.explanation.text.contains("LPF"))
        }

        assertEquals(
            listOf("Playlists verwalten", "${Modality.WINDOW_MODAL}", "true", listOf("Titel", "Id", "Erstelldatum"), listOf("Let's Play"), listOf("Let's Play", "Neu"), false),
            shown,
        )
    }

    /** KB3 tests 24 and 26: Strg+R and F5 "Playlists aktualisieren!", Esc closes the window (it has no cancel button). */
    @Test
    fun theKeysOfTheDialog() {
        val shown = FxThread.run {
            dialogs.open(null)
            val stage = stages.single()
            val keys = ink.stroh.stfuok.adapter.ui.keys.KeyProbe.run {
                fired(stage.scene, shortcut(javafx.scene.input.KeyCode.R), key(javafx.scene.input.KeyCode.F5))
            }
            ink.stroh.stfuok.adapter.ui.keys.Keys.press(stage.scene.root, javafx.scene.input.KeyCode.ESCAPE)
            keys + "${stage.isShowing}"
        }

        assertEquals(listOf("refreshButton", "refreshButton", "false"), shown)
    }
}
