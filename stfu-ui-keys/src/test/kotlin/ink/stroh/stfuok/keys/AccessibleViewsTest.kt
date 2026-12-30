package ink.stroh.stfuok.keys

import javafx.scene.AccessibleAttribute
import javafx.scene.AccessibleRole
import javafx.scene.Node
import javafx.scene.Parent
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.ContextMenu
import javafx.scene.control.Label
import javafx.scene.control.ListView
import javafx.scene.control.Menu
import javafx.scene.control.MenuBar
import javafx.scene.control.MenuItem
import javafx.scene.control.Tab
import javafx.scene.control.TabPane
import javafx.scene.control.TableColumn
import javafx.scene.control.TableView
import javafx.scene.control.TableRow
import javafx.scene.control.TextField
import javafx.scene.control.TitledPane
import javafx.scene.control.Tooltip
import javafx.scene.input.KeyCode
import javafx.scene.layout.VBox
import javafx.stage.Stage
import javafx.stage.Window
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

/** AC3 P4, P5: a loaded view's labels are tied to the fields they name, and its tooltips become help. */
class AccessibleViewsTest {
    @Test
    fun aLabelIsTiedToTheFieldItNamesAlsoWhenTheFieldComesLaterOrInsideATab() {
        val tied = FxThread.run {
            val label = Label("Titel:").apply { properties["labelFor"] = "title" }
            val field = TextField().apply { id = "title" }
            AccessibleViews.prepare(VBox(label, TabPane(Tab("Allgemein", TitledPane("Gruppe", VBox(field))))))
            label.labelFor to field
        }

        assertSame(tied.second, tied.first)
    }

    /**
     * DEC Q396 a: JavaFX on Windows names only a text field or a combo box by the label tied to it, so a list or table
     * tied to a label is read by the label's text (also after it changes); one with its own name keeps it.
     */
    @Test
    fun aListOrTableTiedToALabelIsReadByTheLabelsText() {
        val names = FxThread.run {
            val listLabel = Label("Dateiname:").apply { properties["labelFor"] = "list" }
            val list = ListView<String>().apply { id = "list" }
            val table = TableView<String>().apply { id = "table" }
            val named = ListView<String>().apply { id = "named"; accessibleText = "Eigener Name" }
            AccessibleViews.prepare(
                VBox(listLabel, list, Label("Programme:").apply { properties["labelFor"] = "table" }, table, Label("x").apply { properties["labelFor"] = "named" }, named),
            )
            listLabel.text = "Dateien:"
            listOf(list, table, named).map { it.queryAccessibleAttribute(AccessibleAttribute.TEXT) }
        }

        assertEquals(listOf("Dateien:", "Programme:", "Eigener Name"), names)
    }

    /** DEC Q396 a: a table's row, which gets the focus when the table has it, is read by the texts of its cells. */
    @Test
    fun aTableRowIsReadByItsCellsTexts() {
        val names = FxThread.run {
            fun column(title: String, value: (String) -> String) = TableColumn<String, String>(title).apply {
                setCellValueFactory { javafx.beans.property.SimpleStringProperty(value(it.value)) }
            }
            val table = TableView<String>().apply {
                columns += listOf(column("Name") { it }, column("Länge") { "${it.length}" })
                items += listOf("obs64", "vlc")
            }
            AccessibleViews.prepare(VBox(table))
            Scene(VBox(table), 300.0, 200.0).root.apply { applyCss(); layout() }
            table.lookupAll(".table-row-cell").filterIsInstance<TableRow<*>>().filter { it.index >= 0 }.sortedBy { it.index }.take(3)
                .map { it.queryAccessibleAttribute(AccessibleAttribute.TEXT) }
        }

        assertEquals(listOf("obs64, 5", "vlc, 3", null), names)
    }

    /** A component prepares its own view first; the view around it, with the same ids in other parts, keeps that tie. */
    @Test
    fun aLabelTiedInsideAComponentKeepsItsField() {
        val tied = FxThread.run {
            val own = TextField().apply { id = "title" }
            val label = Label("Titel:").apply { properties["labelFor"] = "title" }
            val component = VBox(label, own).also(AccessibleViews::prepare)
            AccessibleViews.prepare(VBox(component, TextField().apply { id = "title" }))
            label.labelFor to own
        }

        assertSame(tied.second, tied.first)
    }

    /** A prepared component is a scope of its own: the view's label finds the view's field, not the component's. */
    @Test
    fun aViewsLabelFindsTheViewsFieldNotOneOfTheSameIdInsideAComponent() {
        val tied = FxThread.run {
            val component = VBox(TextField().apply { id = "title" }).also(AccessibleViews::prepare)
            val label = Label("Titel:").apply { properties["labelFor"] = "title" }
            val own = TextField().apply { id = "title" }
            AccessibleViews.prepare(VBox(label, own, component))
            label.labelFor to own
        }

        assertSame(tied.second, tied.first)
    }

    @Test
    fun aLabelForAFieldThatIsNotThereFailsAtOnce() {
        val failure = FxThread.run {
            assertFailsWith<IllegalStateException> { AccessibleViews.prepare(VBox(Label("Titel:").apply { properties["labelFor"] = "missing" })) }
        }

        assertEquals("Label \"Titel:\" names no node with the id missing", failure.message)
    }

    @Test
    fun theTooltipsBecomeHelp() {
        val help = FxThread.run {
            val button = Button("+").apply { tooltip = Tooltip("Hinzufügen") }
            AccessibleViews.prepare(VBox(button))
            button.accessibleHelp
        }

        assertEquals("Hinzufügen", help)
    }

    /**
     * AC5 K2: JavaFX's button for a menu in the menu bar does not give its text to a screen reader, so F10 read only
     * "Menu item". The menu bar's skin comes after the view is prepared, when the window is shown.
     */
    @Test
    fun aMenuInTheMenuBarIsReadByItsText() {
        val names = FxThread.run {
            val bar = MenuBar(Menu("Datei"), Menu("Hilfe / Support"))
            val root = VBox(bar).also(AccessibleViews::prepare)
            Scene(root).also { root.applyCss() }
            bar.lookupAll(".menu").map { it.queryAccessibleAttribute(AccessibleAttribute.TEXT) }
        }

        assertEquals(listOf<Any?>("Datei", "Hilfe / Support"), names)
    }

    /**
     * BUG3a test 1 (DEC Q379 a): F10 in the main window opens the first menu at once; the popup's item list is what
     * Windows reads first, and it had no name ("Menu", BUG3).
     */
    @Test
    fun anOpenedMenuOfTheBarNamesItsPopup() {
        val names = FxThread.run {
            val bar = menuBar()
            withShown(bar) {
                bar.menus[0].show()
                openPopupNames()
            }
        }

        assertEquals(listOf<Any?>("Datei"), names)
    }

    /** BUG3a test 2: the arrow key right opens the next menu, which names its own popup. */
    @Test
    fun theNextMenuOpenedNamesItsOwnPopup() {
        val names = FxThread.run {
            val bar = menuBar()
            withShown(bar) {
                bar.menus[0].show()
                bar.menus[1].show()
                openPopupNames()
            }
        }

        assertEquals(listOf<Any?>("Kanal"), names)
    }

    /** BUG3a test 3: JavaFX shows the same popup again; it keeps its name. */
    @Test
    fun aMenuOpenedASecondTimeIsStillNamed() {
        val names = FxThread.run {
            val bar = menuBar()
            withShown(bar) {
                bar.menus[0].show()
                bar.menus[0].hide()
                bar.menus[0].show()
                openPopupNames()
            }
        }

        assertEquals(listOf<Any?>("Datei"), names)
    }

    /** BUG3a test 4: a sub menu's popup gets the sub menu's text; opened as a user does (JavaFX opens it only so). */
    @Test
    fun anOpenedSubMenuNamesItsPopup() {
        val names = FxThread.run {
            val bar = menuBar()
            withShown(bar) {
                bar.menus[0].show()
                listOf(KeyCode.DOWN, KeyCode.DOWN, KeyCode.RIGHT).forEach { Keys.press(openPopup().skin.node, it) }
                openPopupNames()
            }
        }

        assertEquals(listOf<Any?>("Datei", "Mailversand"), names)
    }

    /** BUG3a test 5: only the popups of a menu are named, not a context menu of a control. */
    @Test
    fun aContextMenuOfAControlGetsNoName() {
        val names = FxThread.run {
            val button = Button("Mehr")
            val menu = ContextMenu(MenuItem("Kopieren"))
            val root = VBox(menuBar(), button).also(AccessibleViews::prepare)
            val stage = Stage().apply { scene = Scene(root); show() }
            try {
                menu.show(button, javafx.geometry.Side.BOTTOM, 0.0, 0.0)
                openPopupNames()
            } finally {
                menu.hide()
                stage.close()
            }
        }

        assertEquals(listOf<Any?>(null), names)
    }

    private fun menuBar() = MenuBar(
        Menu("Datei", null, MenuItem("Einstellungen..."), Menu("Mailversand", null, MenuItem("Abmelden"))),
        Menu("Kanal", null, MenuItem("Kanal öffnen")),
    )

    /** Shows [bar] prepared in a window, runs [block], closes every menu and the window. */
    private fun <T> withShown(bar: MenuBar, block: () -> T): T {
        val root = VBox(bar).also(AccessibleViews::prepare)
        val stage = Stage().apply { scene = Scene(root); show() }
        try {
            return block()
        } finally {
            bar.menus.forEach(Menu::hide)
            stage.close()
        }
    }

    /** The popup opened last. */
    private fun openPopup(): ContextMenu = Window.getWindows().filterIsInstance<ContextMenu>().last { it.isShowing }

    /** What a screen reader gets as the name of each open popup's item list (the node with the role CONTEXT_MENU). */
    private fun openPopupNames(): List<Any?> =
        Window.getWindows().filterIsInstance<ContextMenu>().filter { it.isShowing }
            .flatMap { descendants(it.scene.root) }
            .filter { it.accessibleRole == AccessibleRole.CONTEXT_MENU }
            .map { it.queryAccessibleAttribute(AccessibleAttribute.TEXT) }

    private fun descendants(node: Node): List<Node> =
        listOf(node) + ((node as? Parent)?.childrenUnmodifiable.orEmpty()).flatMap(::descendants)
}
