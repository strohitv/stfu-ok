package ink.stroh.stfuok.adapter.ui.paths

import ink.stroh.stfuok.adapter.ui.account.FakeAccountPort
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.SearchOrder
import ink.stroh.stfuok.core.domain.TemplateId
import ink.stroh.stfuok.core.domain.WatchPathId
import ink.stroh.stfuok.core.port.inbound.AccountOverview
import ink.stroh.stfuok.core.port.inbound.AccountState
import ink.stroh.stfuok.core.port.inbound.ErrorCode
import ink.stroh.stfuok.core.port.inbound.TemplateSummary
import ink.stroh.stfuok.core.port.inbound.UpdateWatchPath
import ink.stroh.stfuok.core.port.inbound.UseCaseError
import java.time.ZoneOffset
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The dialog "Pfade bearbeiten" (DEC Q161, T6): the connected channel's directories, one edited at a time. Port calls
 * run on the core executor, property changes on the JavaFX one; both run at once here and mark where.
 */
class PathEditModelTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private var where = "test"
    private fun marking(name: String) = Executor { task -> val before = where; where = name; task.run(); where = before }
    private val accounts = FakeAccountPort { where == "core" }
    private val ports = FakePathPorts { where == "core" }
    private val templates = FakeTemplatePort(ports.calls) { where == "core" }
    private val runs = FakeRunControlPort { where == "core" }
    private val model = PathEditModel(
        accounts, ports, templates, ports, runs, WatchPathPresenter(messages, ZoneOffset.UTC), messages, marking("core"), marking("fx"),
    )
    private val opened = mutableListOf<String>()

    init {
        model.onOpen = { opened += where }
        accounts.overview = AccountOverview(listOf(AccountState(Account(AccountId("UC1"), channelId = "UC1", title = "S"), authorized = true)), null)
        ports.paths += FakePathPorts.view(WatchPathId(1), "/videos/a")
        ports.paths += FakePathPorts.view(WatchPathId(2), "/videos/b", templateId = TemplateId(5)).copy(
            filterPatterns = "*.mov", recursive = true, includeHidden = true, inactive = true, searchOrder = SearchOrder.SIZE_LARGEST_FIRST,
            moveAfterUpload = true, moveTarget = "/videos/done",
        )
        templates.templates = listOf(TemplateSummary(TemplateId(5), "Vlog"))
    }

    private fun fields() = listOf(
        model.directory.get(), model.filter.get(), "${model.template.get()}", "${model.inactive.get()}", "${model.recursive.get()}",
        "${model.hidden.get()}", "${model.order.get()}", "${model.move.get()}", model.moveTarget.get(),
    )

    /** DEC Q161, Q164, T4, T5: opening reads directories, templates (empty first) and orders; nothing is selected yet. */
    @Test
    fun openingReadsTheDirectoriesAndTheChoicesThenShowsTheDialog() {
        model.open()

        assertEquals(listOf("accounts"), accounts.calls)
        assertEquals(listOf("list UC1", "templates UC1"), ports.calls)
        assertEquals(listOf("fx"), opened)
        assertEquals(listOf("/videos/a", "/videos/b"), model.entries.toList())
        assertEquals(listOf("Leeres Standardtemplate", "Vlog"), model.templateChoices.toList())
        assertEquals("Dateiname (aufsteigend)", model.orderChoices.first())
        assertEquals(-1 to false, model.selected.get() to model.editable.get())
    }

    /** DEC T6: selecting a directory fills the edit box with every setting. */
    @Test
    fun selectingADirectoryFillsTheEditBox() {
        model.open()

        model.select(1)

        assertEquals(listOf("/videos/b", "*.mov", "1", "true", "true", "true", "7", "true", "/videos/done"), fields())
        assertEquals(true, model.editable.get())
        model.select(0)
        assertEquals(listOf("/videos/a", "*.mp4;*.mkv", "0", "false", "false", "false", "0", "false", ""), fields())
    }

    /** DEC Q176: a path keeps its binned template: it is offered as "<name> (im Papierkorb)" and saved unchanged. */
    @Test
    fun aBinnedTemplateOfAPathIsOfferedAndKept() {
        ports.paths[0] = ports.paths[0].copy(templateId = TemplateId(7))
        templates.binned = listOf(ink.stroh.stfuok.core.domain.Template(TemplateId(7), AccountId("UC1"), name = "Alt", removedAt = java.time.Instant.EPOCH))
        model.open()
        model.select(0)

        model.save()

        assertEquals(listOf("Leeres Standardtemplate", "Vlog", "Alt (im Papierkorb)"), model.templateChoices.toList())
        assertEquals(TemplateId(7), ports.paths[0].templateId)
    }

    /** DEC Q163: without a connected channel the dialog does not open. */
    @Test
    fun withoutAChannelTheDialogDoesNotOpen() {
        accounts.overview = AccountOverview(emptyList(), null)

        model.open()

        assertEquals(emptyList(), opened)
    }

    /** DEC Q155, T6: "Speichern" sends every setting of the edit box, reads again and keeps the selection. */
    @Test
    fun savingSendsEverySettingAndReadsAgain() {
        model.open()
        model.select(1)
        model.directory.set("/videos/c")
        model.filter.set("*.mp4")
        model.template.set(0)
        model.order.set(2)
        model.move.set(false)
        ports.calls.clear()

        model.save()

        assertEquals(
            listOf(
                "update " + UpdateWatchPath(
                    WatchPathId(2), "/videos/c", ink.stroh.stfuok.core.domain.Template.EMPTY_ID, "*.mp4", recursive = true,
                    includeHidden = true, inactive = true, searchOrder = SearchOrder.CREATION_TIME_OLDEST_FIRST, moveAfterUpload = false,
                    moveTarget = "/videos/done",
                ),
                "list UC1",
            ),
            ports.calls,
        )
        assertEquals(listOf("/videos/a", "/videos/c"), model.entries.toList())
        assertEquals(1 to "/videos/c", model.selected.get() to model.directory.get())
    }

    /** DEC Q156, T6: a refused change shows the German error and keeps what was typed. */
    @Test
    fun aRefusedChangeShowsTheErrorAndKeepsTheEditBox() {
        val errors = mutableListOf<String>()
        model.onError = { errors += "$where $it" }
        model.open()
        model.select(0)
        model.directory.set("videos")
        ports.refusal = UseCaseError(ErrorCode.WATCH_PATH_INVALID)

        model.save()

        assertEquals(listOf("fx Der Ordner muss ein vollständiger Pfad sein."), errors)
        assertEquals("videos", model.directory.get())
    }

    /** DEC T6: "Abbrechen" puts the stored settings back into the edit box. */
    @Test
    fun cancellingPutsTheStoredSettingsBack() {
        model.open()
        model.select(1)
        model.directory.set("/elsewhere")
        model.recursive.set(false)

        model.cancel()

        assertEquals("/videos/b" to true, model.directory.get() to model.recursive.get())
    }

    /** DEC Q164, T6: "+" adds the chosen directory with the empty default template and selects it; no choice adds nothing. */
    @Test
    fun addingStoresTheChosenDirectoryAndSelectsIt() {
        model.open()
        ports.calls.clear()

        model.add(null)
        model.add("/videos/new")

        assertEquals(listOf("add /videos/new 0", "list UC1"), ports.calls)
        assertEquals(2 to "/videos/new", model.selected.get() to model.directory.get())
    }

    /** DEC Q157, N5: "↑" and "↓" move the selected directory; the selection follows; the ends cannot move further. */
    @Test
    fun movingKeepsTheMovedDirectorySelected() {
        model.open()
        model.select(0)
        val atStart = model.canMoveUp.get() to model.canMoveDown.get()
        ports.calls.clear()

        model.moveDown()

        assertEquals(false to true, atStart)
        assertEquals(listOf("move 1 DOWN", "list UC1"), ports.calls)
        assertEquals(listOf("/videos/b", "/videos/a"), model.entries.toList())
        assertEquals(Triple(1, true, false), Triple(model.selected.get(), model.canMoveUp.get(), model.canMoveDown.get()))
        model.moveUp()
        assertEquals(listOf("/videos/a", "/videos/b"), model.entries.toList())
    }

    /** DEC Q155, T6: "-" removes the selected directory; "x" (asked by the view) removes all; nothing stays selected. */
    @Test
    fun removingDeletesTheSelectedOrEveryDirectory() {
        model.open()
        model.select(1)
        ports.calls.clear()

        model.remove()
        val afterOne = model.entries.toList() to model.editable.get()
        model.removeAll()

        assertEquals(listOf("remove 2", "list UC1", "removeAll UC1", "list UC1"), ports.calls)
        assertEquals(listOf("/videos/a") to false, afterOne)
        assertEquals(emptyList(), model.entries.toList())
    }

    /** DEC Q24f, T5: "Alle Videos als hochgeladen markieren" works on the selected directory and shows the old information. */
    @Test
    fun markingAllAsUploadedShowsTheOldInformation() {
        val infos = mutableListOf<String>()
        model.onInfo = { title, text -> infos += "$where $title|${text.take(40)}" }
        model.open()
        model.select(1)
        ports.calls.clear()

        model.markAllAsUploaded()

        assertEquals(listOf("markAllAsUploaded 2"), ports.calls)
        assertEquals(listOf("fx Videos erfolgreich als hochgeladen markiert|Die Videos, die durch diesen Pfad gefund"), infos)
    }

    /** DEC Q158: while the AutoUploader runs, the dialog says that changes count from its next start. */
    @Test
    fun whileTheAutoUploaderRunsTheDialogSaysChangesCountLater() {
        model.open()
        val stopped = model.runActive.get()
        runs.state = ink.stroh.stfuok.core.domain.RunState.AUTO_UPLOADER

        model.open()

        assertEquals(false to true, stopped to model.runActive.get())
        assertEquals("Änderungen gelten ab dem nächsten Start des AutoUploaders.", messages.text("paths.runNotice"))
    }

    /** DEC U1: watching without the queue is a running AutoUploader too. */
    @Test
    fun aWatchingAutoUploaderCountsAsRunning() {
        runs.state = ink.stroh.stfuok.core.domain.RunState.WATCHING

        model.open()

        assertEquals(true, model.runActive.get())
    }
}
