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
        files = { _, _, _, _ -> null },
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

    /** Opens the window with three templates, the middle one selected. */
    private fun openWithThree(): javafx.scene.Scene {
        templates.templates += Template(TemplateId(2), AccountId("UC1"), name = "Vlog")
        templates.templates += Template(TemplateId(3), AccountId("UC1"), name = "Shorts")
        dialogs.open(null)
        @Suppress("UNCHECKED_CAST")
        (stages.single().scene.lookup("#list") as javafx.scene.control.ListView<Any>).selectionModel.select(1)
        return stages.single().scene
    }

    /** KB3 test 28: the templates list's keys while it has the focus; Strg+D "⁂" also elsewhere. */
    @Test
    fun theKeysOfTheTemplatesList() {
        val fired = FxThread.run {
            val scene = openWithThree()
            ink.stroh.stfuok.keys.KeyProbe.run {
                fired(
                    scene, shortcut(javafx.scene.input.KeyCode.N, on = "list"), shortcut(javafx.scene.input.KeyCode.UP), shortcut(javafx.scene.input.KeyCode.DOWN),
                    key(javafx.scene.input.KeyCode.DELETE), shortcut(javafx.scene.input.KeyCode.L), shortcut(javafx.scene.input.KeyCode.D),
                    shortcut(javafx.scene.input.KeyCode.D, on = "name"), shortcut(javafx.scene.input.KeyCode.N),
                )
            }.also { stages.single().hide() }
        }

        assertEquals(listOf("addButton", "upButton", "downButton", "removeButton", "removeAllButton", "duplicateButton", "duplicateButton", "-"), fired)
    }

    /** KB3 test 29: "Veröffentlichung": the slot table's keys while it has the focus; the templates list keeps its own. */
    @Test
    fun theKeysOfTheSlotTable() {
        val fired = FxThread.run {
            val scene = openWithThree()
            val tabs = scene.lookup("#tabs") as javafx.scene.control.TabPane
            tabs.selectionModel.select(tabs.tabs.single { it.id == "publishTab" })
            (scene.lookup("#shouldPublishAt") as javafx.scene.control.CheckBox).isSelected = true
            val add = scene.lookup("#addSlotButton") as javafx.scene.control.Button
            repeat(2) { add.fire() }
            @Suppress("UNCHECKED_CAST")
            (scene.lookup("#slotTable") as javafx.scene.control.TableView<Any>).selectionModel.select(0)
            ink.stroh.stfuok.keys.KeyProbe.run {
                fired(
                    scene, shortcut(javafx.scene.input.KeyCode.N, on = "slotTable"), shortcut(javafx.scene.input.KeyCode.UP), shortcut(javafx.scene.input.KeyCode.DOWN),
                    key(javafx.scene.input.KeyCode.DELETE), shortcut(javafx.scene.input.KeyCode.L), shortcut(javafx.scene.input.KeyCode.N, on = "list"),
                )
            }.also { stages.single().hide() }
        }

        assertEquals(listOf("addSlotButton", "slotUpButton", "slotDownButton", "removeSlotsButton", "clearSlotsButton", "addButton"), fired)
    }

    /** KB3 test 30: Strg+O the thumbnail; the planned-videos list and the JAR list with their own keys while they have the focus. */
    @Test
    fun theKeysOfTheOtherTabs() {
        val fired = FxThread.run {
            val scene = openWithThree()
            val tabs = scene.lookup("#tabs") as javafx.scene.control.TabPane
            model.expertMode.set(true)
            fun show(text: String) = tabs.selectionModel.select(tabs.tabs.single { it.text == text })
            ink.stroh.stfuok.keys.KeyProbe.run {
                show("Sonstiges")
                val other = fired(scene, shortcut(javafx.scene.input.KeyCode.O))
                show("Videos planen")
                val planned = fired(
                    scene, shortcut(javafx.scene.input.KeyCode.N, on = "plannedList"), key(javafx.scene.input.KeyCode.DELETE), shortcut(javafx.scene.input.KeyCode.L),
                )
                show("Kotlin-Scripting (Expertenmodus)")
                ((tabs.selectionModel.selectedItem.content as javafx.scene.layout.VBox).children.first() as javafx.scene.control.TabPane).let { pane ->
                    pane.selectionModel.select(pane.tabs.single { it.text == "Referenzierte JARs" })
                }
                scene.root.applyCss()
                other + planned + fired(scene, shortcut(javafx.scene.input.KeyCode.N, on = "extraJars"))
            }.also { stages.single().hide() }
        }

        assertEquals(listOf("...", "addPlannedButton", "removePlannedButton", "clearPlannedButton", "addJarButton"), fired)
    }

    /** KB3 test 31, PC5: Strg+S saves from a single-line field, the description and a script editor; Enter only from a single-line field. */
    @Test
    fun strgSSavesFromEveryFieldAndEnterOnlyFromASingleLineOne() {
        val fired = FxThread.run {
            val scene = openWithThree()
            model.expertMode.set(true)
            val tabs = scene.lookup("#tabs") as javafx.scene.control.TabPane
            ink.stroh.stfuok.keys.KeyProbe.run {
                val general = fired(
                    scene, shortcut(javafx.scene.input.KeyCode.S, on = "name"), key(javafx.scene.input.KeyCode.ENTER, on = "name"),
                    shortcut(javafx.scene.input.KeyCode.S, on = "description"), key(javafx.scene.input.KeyCode.ENTER, on = "description"),
                )
                tabs.selectionModel.select(tabs.tabs.single { it.text == "Kotlin-Scripting (Expertenmodus)" })
                ((tabs.selectionModel.selectedItem.content as javafx.scene.layout.VBox).children.first() as javafx.scene.control.TabPane).let { pane ->
                    pane.selectionModel.select(pane.tabs.single { it.text == "Upload-Vorbereitungsskript" })
                }
                scene.root.applyCss()
                general + fired(scene, shortcut(javafx.scene.input.KeyCode.S, on = "preparationScript"), key(javafx.scene.input.KeyCode.ENTER, on = "preparationScript"))
            }.also { stages.single().hide() }
        }

        assertEquals(listOf("saveButton", "saveButton", "saveButton", "-", "saveButton", "-"), fired)
    }

    /** KB3 test 32: Strg+PageDown / Strg+PageUp switch the main tabs, and inside "Kotlin-Scripting" its own tabs. */
    @Test
    fun strgPageDownAndUpSwitchTheTabsThatHaveTheFocus() {
        val shown = FxThread.run {
            val scene = openWithThree()
            model.expertMode.set(true)
            val tabs = scene.lookup("#tabs") as javafx.scene.control.TabPane
            ink.stroh.stfuok.keys.KeyProbe.run { fired(scene, shortcut(javafx.scene.input.KeyCode.PAGE_DOWN, on = "name")) }
            val main = tabs.selectionModel.selectedItem.text
            tabs.selectionModel.select(tabs.tabs.single { it.text == "Kotlin-Scripting (Expertenmodus)" })
            val inner = (tabs.selectionModel.selectedItem.content as javafx.scene.layout.VBox).children.first() as javafx.scene.control.TabPane
            inner.selectionModel.select(inner.tabs.single { it.text == "Upload-Vorbereitungsskript" })
            scene.root.applyCss()
            ink.stroh.stfuok.keys.KeyProbe.run { fired(scene, shortcut(javafx.scene.input.KeyCode.PAGE_UP, on = "preparationScript")) }
            listOf(main, inner.selectionModel.selectedItem.text, tabs.selectionModel.selectedItem.text).also { stages.single().hide() }
        }

        assertEquals(listOf("Veröffentlichung", "Referenzierte JARs", "Kotlin-Scripting (Expertenmodus)"), shown)
    }

    /** KB3 test 33, PC4: in a script editor Esc closes the open completion, the next Esc leaves the editor, the next closes the window. */
    @Test
    fun escInAScriptEditorClosesTheCompletionThenLeavesThenCloses() {
        val steps = FxThread.run {
            val scene = openWithThree()
            model.expertMode.set(true)
            val tabs = scene.lookup("#tabs") as javafx.scene.control.TabPane
            tabs.selectionModel.select(tabs.tabs.single { it.text == "Kotlin-Scripting (Expertenmodus)" })
            val inner = (tabs.selectionModel.selectedItem.content as javafx.scene.layout.VBox).children.first() as javafx.scene.control.TabPane
            inner.selectionModel.select(inner.tabs.single { it.text == "Upload-Vorbereitungsskript" })
            scene.root.applyCss()
            val editor = scene.lookup("#preparationScript") as ScriptArea
            editor.replaceText("x = Rea")
            editor.moveTo(7)
            // The edit makes the template unsaved; closing asks, and this test discards.
            answer = true
            editor.requestFocus()
            fun popupShown() = javafx.stage.Window.getWindows().any { it is javafx.stage.Popup && it.isShowing }
            fun state() = "popup=${popupShown()} inEditor=${scene.focusOwner === editor} open=${stages.single().isShowing}"
            ink.stroh.stfuok.keys.Keys.press(editor, javafx.scene.input.KeyCode.SPACE, control = true)
            val opened = state()
            val afterEsc = (1..3).map {
                ink.stroh.stfuok.keys.Keys.press(scene.focusOwner ?: scene.root, javafx.scene.input.KeyCode.ESCAPE)
                state()
            }
            listOf(opened) + afterEsc
        }

        assertEquals(
            listOf(
                "popup=true inEditor=true open=true", "popup=false inEditor=true open=true", "popup=false inEditor=false open=true",
                "popup=false inEditor=false open=false",
            ),
            steps,
        )
    }

    /** KB3 test 34, PC3: Esc closes the window as its close button does, with the same question about unsaved changes. */
    @Test
    fun escClosesTheWindowAsItsCloseButtonDoes() {
        val states = FxThread.run {
            dialogs.open(null)
            val stage = stages.single()
            model.select(0)
            model.title.set("anders")
            ink.stroh.stfuok.keys.Keys.press(stage.scene.root, javafx.scene.input.KeyCode.ESCAPE)
            val kept = stage.isShowing
            answer = true
            ink.stroh.stfuok.keys.Keys.press(stage.scene.root, javafx.scene.input.KeyCode.ESCAPE)
            listOf(kept, stage.isShowing)
        }

        assertEquals(listOf(true, false), states)
        assertEquals(List(2) { "Es gibt ungespeicherte Änderungen. Sollen sie verworfen werden?" }, questions)
    }

    /** KB3 test 35, Q342 b: the menu bar's menus and entries with their keys; an entry presses its button (its tab shown first), "Ansicht" shows the tabs. */
    @Test
    fun theMenuBarHasTheWindowsCommands() {
        val (menus, pressed, views) = FxThread.run {
            val scene = openWithThree()
            val bar0 = scene.lookup(".menu-bar") as javafx.scene.control.MenuBar
            // Without expert mode the scripting tab is missing: its entries are disabled when a menu opens; so are the slot entries.
            fun opened(menu: Int) = bar0.menus[menu].onShowing.handle(javafx.event.Event(javafx.scene.control.Menu.ON_SHOWING))
            opened(1)
            opened(2)
            val disabled = (bar0.menus[1].items + bar0.menus[2].items).filter { it.isDisable }.map { it.text }
            model.expertMode.set(true)
            // The slot buttons are enabled only with "Veröffentlichen um" ticked.
            (scene.lookup("#shouldPublishAt") as javafx.scene.control.CheckBox).isSelected = true
            val bar = scene.lookup(".menu-bar") as javafx.scene.control.MenuBar
            val menus = bar.menus.map { menu ->
                menu.text to menu.items.map { if (it is javafx.scene.control.SeparatorMenuItem) "---" else it.text + (it.accelerator?.let { key -> " [${key.name}]" } ?: "") }
            }
            val tabs = scene.lookup("#tabs") as javafx.scene.control.TabPane
            val pressed = mutableListOf<String>()
            fun all(node: javafx.scene.Node): List<javafx.scene.Node> = listOf(node) + ((node as? javafx.scene.Parent)?.childrenUnmodifiable?.flatMap(::all) ?: emptyList()) +
                ((node as? javafx.scene.control.TabPane)?.tabs?.mapNotNull { it.content }?.flatMap(::all) ?: emptyList())
            all(scene.root).filterIsInstance<javafx.scene.control.Button>().distinct().forEach { button ->
                button.addEventFilter(javafx.event.ActionEvent.ACTION) { event -> pressed += "${button.id}@${tabs.selectionModel.selectedItem.text}"; event.consume() }
            }
            (bar.menus[0].items.dropLast(1) + bar.menus[1].items).filterNot { it is javafx.scene.control.SeparatorMenuItem }.forEach { it.fire() }
            val views = bar.menus[2].items.map { it.fire(); tabs.selectionModel.selectedItem.text }
            // The changes above make the template unsaved; "Schließen" asks like the close button, and this test discards.
            answer = true
            bar.menus[0].items.last().fire()
            Triple(menus, pressed.toList(), views + "${stages.single().isShowing}" + disabled)
        }

        assertEquals(
            listOf(
                "Template" to listOf(
                    "Neues Template", "Duplizieren [Shortcut+D]", "Nach oben", "Nach unten", "Löschen", "Alle löschen", "---", "Speichern [Shortcut+S]", "Verwerfen",
                    "---", "Schließen [Esc]",
                ),
                "Bearbeiten" to listOf(
                    "Startzeit hinzufügen", "Startzeit nach oben", "Startzeit nach unten", "Startzeiten +1 Tag", "Startzeiten -1 Tag", "Startzeiten +1 Woche",
                    "Startzeiten -1 Woche", "Startzeiten löschen", "Alle Startzeiten löschen", "---", "Geplantes Video hinzufügen", "Geplante Videos löschen",
                    "Alle geplanten Videos löschen", "---", "JAR hinzufügen...",
                ),
                "Ansicht" to listOf("Allgemein", "Veröffentlichung", "Sonstiges", "Playlists", "Videos planen", "Benachrichtigungen", "Kotlin-Scripting (Expertenmodus)"),
            ),
            menus,
        )
        assertEquals(
            listOf("addButton", "duplicateButton", "upButton", "downButton", "removeButton", "removeAllButton", "saveButton", "discardButton").map { "$it@Allgemein" } +
                listOf("addSlotButton", "slotUpButton", "slotDownButton", "plusDayButton", "minusDayButton", "plusWeekButton", "minusWeekButton", "removeSlotsButton", "clearSlotsButton")
                    .map { "$it@Veröffentlichung" } +
                listOf("addPlannedButton", "removePlannedButton", "clearPlannedButton").map { "$it@Videos planen" } + "addJarButton@Kotlin-Scripting (Expertenmodus)",
            pressed,
        )
        assertEquals(
            listOf("Allgemein", "Veröffentlichung", "Sonstiges", "Playlists", "Videos planen", "Benachrichtigungen", "Kotlin-Scripting (Expertenmodus)", "false") +
                listOf(
                    "Startzeit hinzufügen", "Startzeit nach oben", "Startzeit nach unten", "Startzeiten +1 Tag", "Startzeiten -1 Tag", "Startzeiten +1 Woche",
                    "Startzeiten -1 Woche", "Startzeiten löschen", "Alle Startzeiten löschen", "JAR hinzufügen...", "Kotlin-Scripting (Expertenmodus)",
                ),
            views,
        )
    }

    /** KB4 test 1, P1: the templates window opens maximized. */
    @Test
    fun theWindowOpensMaximized() {
        val maximized = FxThread.run {
            dialogs.open(null)
            stages.single().isMaximized.also { stages.single().hide() }
        }

        assertEquals(true, maximized)
    }
}
