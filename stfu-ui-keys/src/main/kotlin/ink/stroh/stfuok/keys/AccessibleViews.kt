package ink.stroh.stfuok.keys

import javafx.scene.Node
import javafx.scene.control.Label
import javafx.scene.control.MenuBar
import javafx.scene.control.MenuButton

/**
 * Prepares a loaded view for screen readers (AC3 P4, P5): a Label with the property labelFor="<id>" is tied to the node
 * with that id, also one defined after it or inside a tab (FXML's labelFor="$id" sees only nodes defined before), and
 * every tooltip becomes its control's help ([AccessibleHelp]). A prepared component (fx:root) is a scope of its own:
 * the view around it neither ties its labels again nor finds its ids. JavaFX thread only.
 */
object AccessibleViews {
    private const val PREPARED = "stfu.a11y.prepared"

    fun prepare(root: Node) {
        val nodes = scope(root).toList()
        val byId = nodes.filter { it.id != null }.associateBy { it.id }
        nodes.filterIsInstance<Label>().forEach { label ->
            val id = label.properties["labelFor"] as String? ?: return@forEach
            if (label.labelFor != null) return@forEach
            label.labelFor = byId[id] ?: throw IllegalStateException("Label \"${label.text}\" names no node with the id $id")
        }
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
    }

    /** [root]'s nodes; of a component inside it that was prepared already only the component itself. */
    private fun scope(root: Node): Sequence<Node> =
        viewNodes(root) { it !== root && it.properties[PREPARED] == true }
}
