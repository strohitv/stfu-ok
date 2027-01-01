package ink.stroh.stfuok.keys

import javafx.application.Platform
import javafx.collections.ListChangeListener
import javafx.event.Event
import javafx.event.EventHandler
import javafx.scene.AccessibleRole
import javafx.scene.Node
import javafx.scene.Scene
import javafx.scene.control.ContextMenu
import javafx.scene.control.Label
import javafx.scene.control.ListView
import javafx.scene.control.MenuBar
import javafx.scene.control.MenuButton
import javafx.scene.control.TableView
import javafx.scene.control.TreeTableView
import javafx.scene.control.TreeView
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.scene.input.MouseEvent
import javafx.stage.Window
import javafx.stage.WindowEvent

/**
 * Prepares a loaded view for screen readers (AC3 P4, P5): a Label with the property labelFor="<id>" is tied to the node
 * with that id, also one defined after it or inside a tab (FXML's labelFor="$id" sees only nodes defined before), and
 * every tooltip becomes its control's help ([AccessibleHelp]). A prepared component (fx:root) is a scope of its own:
 * the view around it neither ties its labels again nor finds its ids. JavaFX thread only.
 */
object AccessibleViews {
    private const val PREPARED = "stfuok.a11y.prepared"
    private const val WATCHED = "stfuok.a11y.popupWatched"
    private const val INPUT_WATCHED = "stfuok.a11y.inputWatched"
    private const val LEAD_IN_MILLIS = 150.0
    private val ENTRIES = setOf(AccessibleRole.MENU_ITEM, AccessibleRole.MENU, AccessibleRole.CHECK_MENU_ITEM, AccessibleRole.RADIO_MENU_ITEM)

    fun prepare(root: Node) {
        val nodes = scope(root).toList()
        val byId = nodes.filter { it.id != null }.associateBy { it.id }
        nodes.filterIsInstance<Label>().forEach { label ->
            val id = label.properties["labelFor"] as String? ?: return@forEach
            if (label.labelFor != null) return@forEach
            label.labelFor = byId[id] ?: throw IllegalStateException("Label \"${label.text}\" names no node with the id $id")
        }
        nodes.filterIsInstance<Label>().forEach(::nameListByLabel)
        nodes.filterIsInstance<TableView<*>>().forEach(::nameRows)
        AccessibleHelp.fromTooltips(root)
        nodes.filterIsInstance<MenuBar>().forEach(::nameMenuButtons)
        root.properties[PREPARED] = true
    }

    /**
     * AC5 K2: the skin's button for each menu of the bar answers a screen reader's question for its text with null, so
     * F10 read only "Menu item"; it gets its own text, also when the skin comes later (the window is shown).
     */
    private fun nameMenuButtons(bar: MenuBar) {
        fun name() = bar.lookupAll(".menu").filterIsInstance<MenuButton>()
            .forEach { button -> if (!button.accessibleTextProperty().isBound) button.accessibleTextProperty().bind(button.textProperty()) }
        name()
        bar.skinProperty().addListener { _, _, _ -> name() }
        watchInput(bar.scene)
        bar.sceneProperty().addListener { _, _, scene -> watchInput(scene) }
        popups
    }

    /**
     * BUG3a: when the focus goes to an entry of a popup that just opened. One pulse later was not always enough on
     * Windows (CI runs 52638145576, 52646831302: the arrow key right to the next menu reached nothing), 150 ms always
     * was (the timing run 52610549616). Tests hand in [Platform.runLater] to stay deterministic.
     */
    var leadInLater: (Runnable) -> Unit = { step ->
        javafx.animation.PauseTransition(javafx.util.Duration.millis(LEAD_IN_MILLIS)).apply { setOnFinished { step.run() } }.play()
    }

    /** DEC Q396 a: the rows of a table without a row factory of its own are read by their cells' texts. */
    private fun nameRows(table: TableView<*>) {
        if (table.rowFactory != null) return
        @Suppress("UNCHECKED_CAST")
        (table as TableView<Any?>).setRowFactory { CellsNamedRow() }
    }

    /**
     * DEC Q396 a: JavaFX on Windows takes a tied label as the name only of a text field or a combo box; a list or table
     * tied to [label] is read by its text, unless it has a name of its own.
     */
    private fun nameListByLabel(label: Label) {
        val target = label.labelFor
        if (target !is ListView<*> && target !is TableView<*> && target !is TreeView<*> && target !is TreeTableView<*>) return
        if (target.accessibleTextProperty().isBound || !target.accessibleText.isNullOrBlank()) return
        target.accessibleTextProperty().bind(label.textProperty())
    }

    /** DEC Q383 a: whether the last press in a window with a menu bar or in a popup was a key, not the mouse. */
    private var keyboard = false
    private val keyPressed = EventHandler<KeyEvent> { keyboard = true }
    private val mousePressed = EventHandler<MouseEvent> { keyboard = false }

    /** For F10 ([FirstMenu]), whose own key may come after the menu opened. */
    internal fun openingByKeyboard() {
        popups
        keyboard = true
    }

    private fun watchInput(scene: Scene?) {
        if (scene == null || scene.properties.put(INPUT_WATCHED, true) != null) return
        scene.addEventFilter(KeyEvent.KEY_PRESSED, keyPressed)
        scene.addEventFilter(MouseEvent.MOUSE_PRESSED, mousePressed)
    }

    /**
     * BUG3a (DEC Q379 a): a menu's popup is a "Menu" for Windows, and JavaFX gives its item list no name, so Narrator
     * said only "Menu". When a popup is shown, its item list (the node with the role CONTEXT_MENU) gets the text of the
     * menu its entries belong to. Watches every popup window once.
     */
    private val popups: Unit by lazy {
        Window.getWindows().addListener(ListChangeListener { change ->
            while (change.next()) change.addedSubList.filterIsInstance<ContextMenu>().forEach(::watch)
        })
    }

    private fun watch(popup: ContextMenu) {
        if (popup.properties.put(WATCHED, true) != null) return
        popup.addEventFilter(KeyEvent.KEY_PRESSED, keyPressed)
        popup.addEventFilter(MouseEvent.MOUSE_PRESSED, mousePressed)
        popup.addEventHandler(WindowEvent.WINDOW_SHOWN) {
            name(popup)
            if (keyboard && ofAMenuBar(popup)) leadInLater { leadIn(popup) }
        }
    }

    /** A popup of a menu bar's menu, or of a sub menu in it (not of a context menu: its top menu has a popup). */
    private fun ofAMenuBar(popup: ContextMenu): Boolean {
        val menu = popup.items.firstOrNull()?.parentMenu ?: return false
        return generateSequence(menu) { it.parentMenu }.last().parentPopup == null
    }

    /**
     * BUG3a (DEC Q382 b, Q383 a): a focus change in the pulse a popup opens never reaches Windows, so one pulse later
     * the focus goes to the entry JavaFX focused (a sub menu's first) through the named item list, else (F10, the next
     * menu with the arrow key right) to the entry the arrow key Down reaches.
     */
    private fun leadIn(popup: ContextMenu) {
        if (!popup.isShowing) return
        val entry = popup.scene.focusOwner?.takeIf { it.accessibleRole in ENTRIES }
        if (entry != null) {
            itemList(popup)?.requestFocus()
            entry.requestFocus()
            return
        }
        val node = popup.skin?.node ?: return
        Event.fireEvent(node, KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.DOWN, false, false, false, false))
    }

    private fun itemList(popup: ContextMenu): Node? =
        viewNodes(popup.scene.root).firstOrNull { it.accessibleRole == AccessibleRole.CONTEXT_MENU }

    private fun name(popup: ContextMenu) {
        val menu = popup.items.firstOrNull()?.parentMenu ?: return
        val list = itemList(popup) ?: return
        list.accessibleTextProperty().unbind()
        list.accessibleTextProperty().bind(menu.textProperty())
    }

    /** [root]'s nodes; of a component inside it that was prepared already only the component itself. */
    private fun scope(root: Node): Sequence<Node> =
        viewNodes(root) { it !== root && it.properties[PREPARED] == true }
}
