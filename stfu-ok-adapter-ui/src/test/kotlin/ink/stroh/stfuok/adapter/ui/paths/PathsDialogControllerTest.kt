package ink.stroh.stfuok.adapter.ui.paths

import ink.stroh.stfuok.adapter.ui.account.FakeAccountPort
import ink.stroh.stfuok.adapter.ui.fx.FxThread
import ink.stroh.stfuok.adapter.ui.fx.FxmlViews
import ink.stroh.stfuok.adapter.ui.i18n.UiLanguage
import ink.stroh.stfuok.adapter.ui.i18n.UiMessages
import ink.stroh.stfuok.core.domain.Account
import ink.stroh.stfuok.core.domain.AccountId
import ink.stroh.stfuok.core.domain.WatchPathId
import ink.stroh.stfuok.core.port.inbound.AccountOverview
import ink.stroh.stfuok.core.port.inbound.AccountState
import javafx.scene.Parent
import javafx.scene.control.Button
import javafx.scene.control.ListView
import java.time.ZoneOffset
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** The dialog "Pfade bearbeiten" (DEC Q161, T6, T7): its controls follow the [PathEditModel]. */
class PathsDialogControllerTest {
    private val messages = UiMessages.load(UiLanguage("de"), UiMessages.BASE_NAME)
    private val now = Executor { it.run() }
    private val accounts = FakeAccountPort().apply {
        overview = AccountOverview(listOf(AccountState(Account(AccountId("UC1"), channelId = "UC1", title = "S"), authorized = true)), null)
    }
    private val ports = FakePathPorts().apply {
        paths += FakePathPorts.view(WatchPathId(1), "/videos/a")
        paths += FakePathPorts.view(WatchPathId(2), "/videos/b")
    }
    private val model = PathEditModel(
        accounts, ports, FakeTemplatePort(ports.calls), ports, FakeRunControlPort(), WatchPathPresenter(messages, ZoneOffset.UTC), messages,
        now, now,
    )
    private val views = FxmlViews(messages) { PathsDialogController() }
    private val chosen = ArrayDeque<String?>()
    private val questions = mutableListOf<String>()
    private var answer = false

    private fun <T> withDialog(block: (Parent, PathsDialogController) -> T): T = FxThread.run {
        val (root, controller) = views.loadWithController<PathsDialogController>("paths-dialog")
        controller.bind(model, { _, _ -> chosen.removeFirstOrNull() }) { question -> questions += question; answer }
        model.open()
        block(root, controller)
    }

    private fun button(root: Parent, text: String) = root.lookupAll(".button").map { it as Button }.first { it.text == text }

    @Suppress("UNCHECKED_CAST")
    private fun list(root: Parent) = root.lookup(".list-view") as ListView<String>

    /** DEC T6: selecting fills the edit box; hidden directories need recursion, the move target needs moving. */
    @Test
    fun selectingFillsTheEditBoxAndTheDependentControlsFollow() {
        val shown = withDialog { root, c ->
            val before = c.editBox.isDisabled
            list(root).selectionModel.select(1)
            val hiddenOff = c.hidden.isDisabled to c.moveTarget.isDisabled
            c.recursive.isSelected = true
            c.move.isSelected = true
            listOf(
                "$before", c.directory.text, "$hiddenOff", "${c.hidden.isDisabled} ${c.moveTarget.isDisabled}",
                "${c.template.items} ${c.order.items.size}",
            )
        }

        assertEquals(listOf("true", "/videos/b", "(true, true)", "false false", "[Leeres Standardtemplate] 8"), shown)
    }

    /** DEC T6, T7: "+" adds the chosen directory, a cancelled choice nothing; "Speichern" sends the typed values. */
    @Test
    fun addingAndSavingGoThroughTheModel() {
        chosen += listOf(null, "/videos/new")

        withDialog { root, c ->
            button(root, "+").fire()
            button(root, "+").fire()
            c.filter.text = "*.mov"
            c.save()
        }

        assertEquals(listOf("list UC1", "templates UC1", "add /videos/new 0", "list UC1"), ports.calls.take(4))
        assertEquals("*.mov", ports.paths.last().filterPatterns)
    }

    /** DEC Q161: "x" asks first and removes all only on yes. */
    @Test
    fun removingAllAsksFirst() {
        withDialog { root, _ ->
            button(root, "x").fire()
            answer = true
            button(root, "x").fire()
        }

        assertEquals(List(2) { "Sollen wirklich alle Pfade gelöscht werden?" }, questions)
        assertEquals(1, ports.calls.count { it.startsWith("removeAll") })
    }
}
