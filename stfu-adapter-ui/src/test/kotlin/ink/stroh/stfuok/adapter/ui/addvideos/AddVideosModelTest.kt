package ink.stroh.stfuok.adapter.ui.addvideos

import ink.stroh.stfuok.adapter.ui.account.FakeAccountPort
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.adapter.ui.playlists.FakePlaylistPort
import ink.stroh.stfuok.adapter.ui.templates.FakeCatalog
import ink.stroh.stfuok.adapter.ui.templates.FakeTemplatePort
import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.port.inbound.AccountOverview
import ink.stroh.stfuok.core.port.inbound.AccountState
import java.time.ZoneId
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The add-videos dialog (old W3, DEC Q1, Q56-Q59, Q218-Q220, W1). Port calls queue up on the core executor and run when
 * the test says so; property changes run at once on the JavaFX executor.
 */
class AddVideosModelTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private var where = "test"
    private val pending = ArrayDeque<Runnable>()
    private val core = Executor { pending += it }
    private val fx = Executor { task -> val before = where; where = "fx"; task.run(); where = before }
    private val accounts = FakeAccountPort { where == "core" }.apply {
        overview = AccountOverview(listOf(AccountState(Account(AccountId("UC1"), channelId = "UC1", title = "S"), authorized = true)), "ich@example.org")
    }
    private val manual = FakeManualUploadPort { where == "core" }
    private val templates = FakeTemplatePort { where == "core" }
    private val catalog = FakeCatalog { where == "core" }
    private val playlists = FakePlaylistPort { where == "core" }
    private val model = AddVideosModel(accounts, manual, templates, catalog, playlists, messages, ZoneId.of("Europe/Berlin"), core, fx)

    private fun runCore() {
        while (pending.isNotEmpty()) {
            val task = pending.removeFirst()
            where = "core"
            task.run()
            where = "test"
        }
    }

    private fun opened() = model.also { it.open(); runCore() }

    /** DEC Q218: preparing runs on the core executor; meanwhile the dialog says so and its buttons are disabled. */
    @Test
    fun addedFilesArePreparedInTheBackground() {
        opened()

        model.add(listOf("/videos/a.mp4", "/videos/b.mp4"))
        val during = listOf(model.busy.get(), model.busyText.get())
        runCore()

        assertEquals(listOf(true, "Videos werden vorbereitet ..."), during)
        assertEquals(false, model.busy.get())
        assertEquals(listOf("a.mp4", "b.mp4"), model.rows.map { it.text })
        assertEquals(listOf("prepare UC1 [/videos/a.mp4, /videos/b.mp4]"), manual.calls)
    }

    /** DEC Q218: files that do not exist are listed in one message. */
    @Test
    fun missingFilesAreListedInOneMessage() {
        val errors = mutableListOf<String>()
        model.onError = { errors += "$where $it" }
        opened()

        model.add(listOf("/missing/a.mp4", "/videos/b.mp4", "/missing/c.mp4"))
        runCore()

        assertEquals(listOf("b.mp4"), model.rows.map { it.text })
        assertEquals(listOf("fx " + messages.text("addVideos.missing", "/missing/a.mp4\n/missing/c.mp4")), errors)
    }

    /** DEC Q59, Q219: a file already queued or uploaded is marked, not blocked. */
    @Test
    fun duplicatesAreMarked() {
        manual.duplicates["/videos/a.mp4"] = ink.stroh.stfuok.core.port.inbound.DraftDuplicate.QUEUED
        manual.duplicates["/videos/b.mp4"] = ink.stroh.stfuok.core.port.inbound.DraftDuplicate.ARCHIVED
        opened()

        model.add(listOf("/videos/a.mp4", "/videos/b.mp4", "/videos/c.mp4"))
        runCore()

        assertEquals(listOf("a.mp4 (bereits in der Warteschlange)", "b.mp4 (bereits hochgeladen)", "c.mp4"), model.rows.map { it.text })
    }

    /** DEC W1: showing a row fills the editor for a new upload with the channel's choices; edits stay with their draft. */
    @Test
    fun theEditorShowsTheFocusedDraftAndKeepsItsEdits() {
        playlists.cached[AccountId("UC1")] = listOf(ink.stroh.stfuok.core.domain.Playlist("PL1", "LP", null))
        opened()
        model.add(listOf("/videos/a.mp4", "/videos/b.mp4"))
        runCore()

        model.show(0)
        val first = listOf(model.editor.title.get(), model.editor.newUpload.get(), model.editor.categoryChoices.toList(), model.editor.notifications.mailEnabled.get(), model.editor.playlist.choices.toList())
        model.editor.title.set("Mein Titel")
        model.show(1)
        val second = model.editor.title.get()
        model.show(0)

        assertEquals(listOf("a.mp4", true, listOf("Gaming", "Menschen & Blogs"), true, listOf("LP")), first)
        assertEquals("b.mp4", second)
        assertEquals("Mein Titel", model.editor.title.get())
    }

    private fun names() = model.rows.map { it.text }

    /** Old W3 buttons: "↑" and "↓" move the selected rows, "-" discards them, "x" discards all. */
    @Test
    fun rowsAreMovedAndDiscarded() {
        opened()
        model.add(listOf("/videos/a.mp4", "/videos/b.mp4", "/videos/c.mp4", "/videos/d.mp4"))
        runCore()
        manual.calls.clear()

        model.moveUp(listOf(2, 3))
        val up = names()
        model.moveDown(listOf(0))
        val down = names()
        model.remove(listOf(0, 3))
        runCore()
        val removed = names()
        model.clear()
        runCore()

        assertEquals(listOf("a.mp4", "c.mp4", "d.mp4", "b.mp4"), up)
        assertEquals(listOf("c.mp4", "a.mp4", "d.mp4", "b.mp4"), down)
        assertEquals(listOf("a.mp4", "d.mp4"), removed)
        assertEquals(emptyList(), names())
        assertEquals(listOf("discard [3, 2]", "discard [1, 4]"), manual.calls)
    }

    /** Old W4, DEC W1: the channel's templates (no binned ones); "Einspielen" replaces the selected drafts and their edits. */
    @Test
    fun aTemplateReplacesTheSelectedDrafts() {
        templates.templates += ink.stroh.stfuok.core.domain.Template(ink.stroh.stfuok.core.domain.TemplateId(5), AccountId("UC1"), name = "LP")
        templates.templates += ink.stroh.stfuok.core.domain.Template(ink.stroh.stfuok.core.domain.TemplateId(6), AccountId("UC1"), name = "Alt")
        templates.binned += ink.stroh.stfuok.core.domain.TemplateId(6)
        opened()
        model.add(listOf("/videos/a.mp4", "/videos/b.mp4"))
        runCore()
        model.show(1)
        model.editor.title.set("verworfen")
        manual.calls.clear()

        model.applyTemplate(listOf(1), 0)
        runCore()

        assertEquals(listOf("LP"), model.templateNames)
        assertEquals(listOf("applyTemplate [2] 5"), manual.calls)
        assertEquals("5:b.mp4", model.editor.title.get())
        model.show(0)
        model.show(1)
        assertEquals("5:b.mp4", model.editor.title.get())
    }

    /** DEC W1: "Hinzufügen" confirms every draft in list order with its edits; success closes, a refusal stays open. */
    @Test
    fun addingConfirmsTheDraftsInListOrder() {
        val closed = mutableListOf<String>()
        val errors = mutableListOf<String>()
        model.onClose = { closed += where }
        model.onError = { errors += it }
        opened()
        model.add(listOf("/videos/a.mp4", "/videos/b.mp4"))
        runCore()
        model.show(0)
        model.editor.title.set("Erstes")
        model.moveDown(listOf(0))
        val refusal = ink.stroh.stfuok.core.port.inbound.UseCaseError(ink.stroh.stfuok.core.port.inbound.ErrorCode.NO_CHANNEL)
        manual.confirmRefusal = refusal
        manual.calls.clear()

        model.confirm()
        runCore()
        val refused = closed.toList()
        manual.confirmRefusal = null
        model.confirm()
        runCore()

        assertEquals(listOf("confirm 2=b.mp4, 1=Erstes", "confirm 2=b.mp4, 1=Erstes"), manual.calls)
        assertEquals(listOf(messages.text(refusal.message)), errors)
        assertEquals(emptyList(), refused)
        assertEquals(listOf("fx"), closed)
    }

    /** DEC Q220: "Abbrechen" or closing discards every draft without asking; after "Hinzufügen" nothing is left to discard. */
    @Test
    fun cancellingDiscardsTheDrafts() {
        opened()
        model.add(listOf("/videos/a.mp4", "/videos/b.mp4"))
        runCore()
        manual.calls.clear()

        model.cancel()
        runCore()
        model.add(listOf("/videos/c.mp4"))
        runCore()
        model.confirm()
        runCore()
        model.cancel()
        runCore()

        assertEquals(listOf("discard [1, 2]", "prepare UC1 [/videos/c.mp4]", "confirm 3=c.mp4"), manual.calls)
    }
}
