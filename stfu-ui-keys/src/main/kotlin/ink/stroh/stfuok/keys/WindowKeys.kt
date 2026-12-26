package ink.stroh.stfuok.keys

import javafx.scene.Node
import javafx.scene.Parent
import javafx.scene.Scene
import javafx.scene.control.Button
import javafx.scene.control.ButtonBase
import javafx.scene.control.ListView
import javafx.scene.control.MenuButton
import javafx.scene.control.TabPane
import javafx.scene.control.TableView
import javafx.scene.control.Tooltip
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyCodeCombination
import javafx.scene.input.KeyEvent
import javafx.scene.input.KeyCombination
import java.util.Locale

/**
 * The keys of a window (KB3 P2, P3): a button's shortcut is written in its FXML as `<properties shortcut="Shortcut+S"/>`
 * and fires the button while it is enabled and shown (a button on a tab that is not shown does not fire, DEC Q337 a).
 * With `shortcutFor="<fx:id of a list>"` the key acts only while that list has the focus (several lists with the same
 * keys in one window). Also installs the Esc rule of the text fields (DEC Q261 a).
 */
object WindowKeys {
    const val SHORTCUT = "shortcut"
    const val SHORTCUT_FOR = "shortcutFor"
    /** Set in code: the key of this button is off for now (one of a start/stop pair on the same key). */
    const val SHORTCUT_OFF = "shortcutOff"
    const val SHORTCUT_MAC = "shortcutMac"

    /** [close], for a window without a cancel button, is called on Esc (KB3 PB3). */
    fun install(scene: Scene, locale: Locale, os: String = System.getProperty("os.name"), close: (() -> Unit)? = null) {
        val names = MenuKeys(locale, os)
        val mac = os.startsWith("Mac")
        // Once per scene: a window shown inside another (the playlist service window in the control program) only names its keys.
        if (scene.properties.put(INSTALLED, true) != null) return nameKeys(scene, names)
        // A filter, not accelerators: a focused list would take Strg+Up/Down and F2 before an accelerator sees them. The
        // buttons are looked up at each key, as tabs come and go (the templates window's "Kotlin-Scripting").
        scene.addEventFilter(KeyEvent.KEY_PRESSED) { event ->
            val typing = EscapeLeavesTextFields.isTextField(scene.focusOwner)
            // A key of the list that has the focus comes before the same key of the window (Strg+G of a task, of the connection).
            val shortcuts = buttons(scene.root).filter { it.properties[SHORTCUT_OFF] != true }
                .flatMap { button -> keys(button, mac).map { key -> key to button } }.sortedBy { (_, button) -> button.properties[SHORTCUT_FOR] == null }
            val button = shortcuts.firstOrNull { (key, button) ->
                key.match(event) && !button.isDisabled && shown(button) && !(typing && changesList(key)) && forFocus(scene, button)
            }?.second
            if (button != null) {
                // A menu button's key opens its menu (the control program's "Dienst").
                if (button is MenuButton) button.show() else button.fire()
                event.consume()
            } else {
                fromList(scene, event)
            }
        }
        nameKeys(scene, names)
        EscapeLeavesTextFields.install(scene)
        // A handler, not a filter: a text field's Esc (leaving it) and an open popup come first.
        if (close != null) scene.addEventHandler(KeyEvent.KEY_PRESSED) { event ->
            val cancels = all(scene.root).any { it is Button && it.isCancelButton && !it.isDisabled && shown(it) }
            if (event.code == KeyCode.ESCAPE && !event.isConsumed && !cancels) {
                close()
                event.consume()
            }
        }
        scene.addEventFilter(KeyEvent.KEY_PRESSED) { event -> switchTabs(scene, event) }
    }

    /**
     * DEC Q337 a: Strg+PageDown / Strg+PageUp show the next / previous tab of the tab pane that has the focus or, if none
     * has it, of the window's first one, also where a field or list would take the keys.
     */
    private fun switchTabs(scene: Scene, event: KeyEvent) {
        if (!event.isShortcutDown || event.isShiftDown || event.isAltDown) return
        if (event.code != KeyCode.PAGE_DOWN && event.code != KeyCode.PAGE_UP) return
        val focused = generateSequence(scene.focusOwner) { it.parent }.filterIsInstance<TabPane>().firstOrNull()
        val tabs = focused ?: (scene.root.lookup(".tab-pane") as? TabPane) ?: return
        if (event.code == KeyCode.PAGE_DOWN) tabs.selectionModel.selectNext() else tabs.selectionModel.selectPrevious()
        event.consume()
    }

    /**
     * Names the keys in the tooltips of the buttons in the scene graph now; again when a tab pane's tabs or shown tab
     * change, as the skins add a tab's content only then.
     */
    private fun nameKeys(scene: Scene, names: MenuKeys) {
        // The skins put the tabs' content into the scene graph.
        scene.root.applyCss()
        all(scene.root).filter { it.properties.put(NAMED, true) == null }.forEach { button -> showKeys(button, names) }
        tabPanes(scene.root).filter { it.properties.put(NAMED, true) == null }.forEach { tabs ->
            tabs.tabs.addListener(javafx.collections.ListChangeListener { nameKeys(scene, names) })
            tabs.selectionModel.selectedItemProperty().addListener { _, _, _ -> nameKeys(scene, names) }
        }
    }

    private const val NAMED = "windowKeys.named"
    private const val INSTALLED = "windowKeys.installed"

    private fun tabPanes(node: Node): List<TabPane> =
        (if (node is TabPane) listOf(node) else emptyList()) + ((node as? Parent)?.childrenUnmodifiable?.flatMap(::tabPanes) ?: emptyList())

    /** DEC Q340 a: the tooltip names the keys ("Neu lesen (Strg+R, F5)", "Strg+S"), Enter and Esc of the default and cancel button too. */
    private fun showKeys(button: ButtonBase, names: MenuKeys) {
        val keys = listOfNotNull(
            KeyCodeCombination(KeyCode.ENTER).takeIf { (button as? Button)?.isDefaultButton == true },
            KeyCodeCombination(KeyCode.ESCAPE).takeIf { (button as? Button)?.isCancelButton == true },
        ) + (if (button.properties[SHORTCUT] is String) keys(button, names.mac) else emptyList())
        if (keys.isEmpty()) return
        val text = keys.joinToString(", ") { names.named(it).displayText }
        val own = button.tooltip
        if (own == null) button.tooltip = Tooltip(text) else own.text = "${own.text} ($text)"
    }

    /** A list that is not being edited would keep Enter and Esc; in a dialog they are the default and the cancel button. */
    private fun fromList(scene: Scene, event: KeyEvent) {
        val list = scene.focusOwner
        val idle = (list is ListView<*> && list.editingIndex < 0) || (list is TableView<*> && list.editingCell == null)
        if (!idle || event.isShortcutDown || event.isShiftDown || event.isAltDown) return
        val wanted: (Button) -> Boolean = when (event.code) {
            KeyCode.ENTER -> Button::isDefaultButton
            KeyCode.ESCAPE -> Button::isCancelButton
            else -> return
        }
        val button = all(scene.root).filterIsInstance<Button>().firstOrNull { wanted(it) && !it.isDisabled && shown(it) } ?: return
        button.fire()
        event.consume()
    }

    /** KB3 PC1: a button with `shortcutFor` (the fx:id of its list) acts only while the focus is in that list. */
    private fun forFocus(scene: Scene, button: ButtonBase): Boolean {
        val list = button.properties[SHORTCUT_FOR] as? String ?: return true
        return generateSequence(scene.focusOwner) { it.parent }.any { it.id == list }
    }

    /** KB3 PB2: the keys that change a list (Del, F2, Strg+L, Strg+Up, Strg+Down) do nothing while a text field has the focus. */
    private fun changesList(key: KeyCombination): Boolean {
        val code = (key as? KeyCodeCombination)?.code ?: return false
        val shortcut = key.shortcut == KeyCombination.ModifierValue.DOWN
        return (!shortcut && code in setOf(KeyCode.DELETE, KeyCode.F2)) || (shortcut && code in setOf(KeyCode.L, KeyCode.UP, KeyCode.DOWN))
    }

    /** The keys of [button], several separated by commas ("Shortcut+R, F5"); on macOS `shortcutMac` where it has one. */
    fun keys(button: ButtonBase, mac: Boolean = false): List<KeyCombination> =
        ((if (mac) button.properties[SHORTCUT_MAC] as? String else null) ?: button.properties[SHORTCUT] as String)
            .split(',').map { KeyCombination.valueOf(it.trim()) }

    private fun buttons(node: Node): List<ButtonBase> = all(node).filter { it.properties[SHORTCUT] is String }

    private fun all(node: Node): List<ButtonBase> =
        (if (node is ButtonBase) listOf(node) else emptyList()) + ((node as? Parent)?.childrenUnmodifiable?.flatMap(::all) ?: emptyList())

    /** Visible up to the scene's root; the content of a tab that is not shown is invisible. */
    private fun shown(node: Node): Boolean = generateSequence(node) { it.parent }.all { it.isVisible }
}
