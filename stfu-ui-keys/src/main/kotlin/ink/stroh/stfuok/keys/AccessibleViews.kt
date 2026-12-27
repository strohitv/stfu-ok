package ink.stroh.stfuok.keys

import javafx.scene.Node
import javafx.scene.control.Label

/**
 * Prepares a loaded view for screen readers (AC3 P4, P5): a Label with the property labelFor="<id>" is tied to the node
 * with that id, also one defined after it or inside a tab (FXML's labelFor="$id" sees only nodes defined before), and
 * every tooltip becomes its control's help ([AccessibleHelp]). JavaFX thread only.
 */
object AccessibleViews {
    fun prepare(root: Node) {
        val nodes = viewNodes(root).toList()
        val byId = nodes.filter { it.id != null }.associateBy { it.id }
        nodes.filterIsInstance<Label>().forEach { label ->
            val id = label.properties["labelFor"] as String? ?: return@forEach
            if (label.labelFor != null) return@forEach
            label.labelFor = byId[id] ?: throw IllegalStateException("Label \"${label.text}\" names no node with the id $id")
        }
        AccessibleHelp.fromTooltips(root)
    }
}
