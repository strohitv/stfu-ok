package ink.stroh.stfuok.adapter.ui.keys

import javafx.scene.Node
import javafx.scene.Parent
import javafx.scene.control.ButtonBase
import javafx.scene.control.Menu
import javafx.scene.control.MenuBar
import javafx.scene.control.MenuItem
import javafx.scene.control.Tab
import javafx.scene.control.TabPane
import java.util.ResourceBundle

/**
 * The menu bar of a window whose commands are its buttons (KB3, DEC Q340 b), written in the FXML: an entry with
 * `<properties fires="<fx:id of a button>"/>` presses that button (its tab shown first) and is enabled like it (checked
 * when the menu opens);
 * `shows="<fx:id of a tab>"` shows that tab; `closes="true"` closes the window. The keys are written as in the main menu.
 */
object MenuEntries {
    fun wire(bar: MenuBar, root: Parent, texts: ResourceBundle, os: String = System.getProperty("os.name"), close: () -> Unit = {}) {
        val keys = MenuKeys(texts, os)
        entries(bar.menus).forEach { item ->
            item.accelerator?.let { item.accelerator = keys.named(it) }
            // Looked up when used: a tab can be missing for now (the templates window's "Kotlin-Scripting").
            (item.properties["fires"] as? String)?.let { id ->
                item.setOnAction {
                    val button = find(root, id) as? ButtonBase ?: return@setOnAction
                    tabsOf(root, button).forEach { (pane, tab) -> pane.selectionModel.select(tab) }
                    button.fire()
                }
            }
            (item.properties["shows"] as? String)?.let { id -> item.setOnAction { tab(root, id)?.let { (pane, tab) -> pane.selectionModel.select(tab) } } }
            if (item.properties["closes"] == "true") item.setOnAction { close() }
        }
        // Enabled like its button, or while its tab exists; checked each time the menu opens.
        bar.menus.forEach { menu ->
            menu.setOnShowing { entries(menu.items).forEach { item -> item.isDisable = !enabled(root, item) } }
        }
    }

    private fun enabled(root: Parent, item: MenuItem): Boolean {
        (item.properties["fires"] as? String)?.let { id -> return (find(root, id) as? ButtonBase)?.isDisabled == false }
        (item.properties["shows"] as? String)?.let { id -> return tab(root, id) != null }
        return true
    }

    private fun tab(root: Parent, id: String): Pair<TabPane, Tab>? =
        tabPanes(root).firstNotNullOfOrNull { pane -> pane.tabs.firstOrNull { it.id == id }?.let { pane to it } }

    private fun entries(items: List<MenuItem>): List<MenuItem> = items.flatMap { if (it is Menu) entries(it.items) else listOf(it) }

    /** The nodes under [node], with the content of every tab, shown or not. */
    private fun nodes(node: Node): List<Node> = listOf(node) +
        ((node as? TabPane)?.tabs?.mapNotNull { it.content }?.flatMap(::nodes) ?: ((node as? Parent)?.childrenUnmodifiable?.flatMap(::nodes) ?: emptyList()))

    private fun find(root: Parent, id: String): Node? = nodes(root).firstOrNull { it.id == id }

    private fun tabPanes(root: Parent): List<TabPane> = nodes(root).filterIsInstance<TabPane>()

    /** The tabs that hold [node], outermost first. */
    private fun tabsOf(root: Parent, node: Node): List<Pair<TabPane, Tab>> =
        tabPanes(root).flatMap { pane -> pane.tabs.filter { tab -> tab.content?.let { node in nodes(it) } == true }.map { pane to it } }
}
