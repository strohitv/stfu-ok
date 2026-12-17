package ink.stroh.stfuok.adapter.ui.playlists

import ink.stroh.stfuok.adapter.ui.account.FakeAccountPort
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.Playlist
import ink.stroh.stfuok.core.port.inbound.AccountOverview
import ink.stroh.stfuok.core.port.inbound.AccountState
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The dialog "Playlists verwalten" (old W11, DEC Q193): the connected channel's cached playlists and the refresh.
 * Port calls run on the core executor, property changes on the JavaFX one; both run at once here and mark where.
 */
class PlaylistsModelTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private var where = "test"
    private fun marking(name: String) = Executor { task -> val before = where; where = name; task.run(); where = before }
    private val accounts = FakeAccountPort { where == "core" }
    private val playlists = FakePlaylistPort { where == "core" }
    private val model = PlaylistsModel(accounts, playlists, messages, ZoneId.of("Europe/Berlin"), marking("core"), marking("fx"))
    private val channel = AccountId("UC1")
    private val opened = mutableListOf<String>()

    init {
        model.onOpen = { opened += where }
        accounts.overview = AccountOverview(listOf(AccountState(Account(channel, channelId = "UC1", title = "S"), authorized = true)), null)
    }

    private fun rows() = model.rows.map { "${it.title} | ${it.id} | ${it.created}" }

    /** RefreshPlaylistsForm.cs:63: Titel, Id and Erstelldatum "dd.MM.yyyy HH:mm" in the system zone; no date stays empty. */
    @Test
    fun openingShowsTheCachedPlaylists() {
        playlists.cached[channel] = listOf(Playlist("PL1", "Let's Play", Instant.parse("2026-03-01T17:05:00Z")), Playlist("PL2", "Vlogs", null))

        model.open()

        assertEquals(listOf("Let's Play | PL1 | 01.03.2026 18:05", "Vlogs | PL2 | "), rows())
        assertEquals(listOf("playlists UC1"), playlists.calls)
        assertEquals(listOf("fx"), opened)
    }

    /** DEC Q50, Q193: "Playlists aktualisieren!" shows the new list; a refusal shows its German text and keeps the old one. */
    @Test
    fun refreshingShowsTheNewListOrTheErrorAndKeepsTheOld() {
        val errors = mutableListOf<String>()
        model.onError = { errors += "$where $it" }
        playlists.cached[channel] = listOf(Playlist("PL1", "Let's Play", null))
        model.open()
        playlists.fromYouTube = listOf(Playlist("PL1", "Let's Play", null), Playlist("PL3", "Neu", null))

        model.refresh()
        val refreshed = rows()
        val refusal = ink.stroh.stfuok.core.port.inbound.UseCaseError(ink.stroh.stfuok.core.port.inbound.ErrorCode.YOUTUBE_QUOTA_EXCEEDED, listOf("quota exceeded"))
        playlists.refusal = refusal
        model.refresh()

        assertEquals(listOf("Let's Play | PL1 | ", "Neu | PL3 | "), refreshed)
        assertEquals(refreshed, rows())
        assertEquals(listOf("fx ${messages.text(refusal.message)}"), errors)
        assertEquals(listOf("playlists UC1", "refreshPlaylists UC1", "refreshPlaylists UC1"), playlists.calls)
    }

    /** A failed read shows the German error instead of the dialog. */
    @Test
    fun aFailedReadShowsTheErrorInsteadOfTheDialog() {
        val errors = mutableListOf<String>()
        model.onError = { errors += "$where $it" }
        val refusal = ink.stroh.stfuok.core.port.inbound.UseCaseError(ink.stroh.stfuok.core.port.inbound.ErrorCode.PERMISSION_DENIED, listOf("READ"))
        playlists.readRefusal = refusal

        model.open()

        assertEquals(listOf("fx ${messages.text(refusal.message)}"), errors)
        assertEquals(emptyList(), opened)
    }
}
