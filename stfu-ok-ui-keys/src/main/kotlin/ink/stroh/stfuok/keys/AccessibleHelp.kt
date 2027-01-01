package ink.stroh.stfuok.keys

import javafx.beans.value.ChangeListener
import javafx.scene.Node
import javafx.scene.Parent
import javafx.scene.control.Accordion
import javafx.scene.control.ButtonBar
import javafx.scene.control.Control
import javafx.scene.control.ScrollPane
import javafx.scene.control.SplitPane
import javafx.scene.control.TabPane
import javafx.scene.control.TitledPane
import javafx.scene.control.ToolBar
import javafx.scene.control.Tooltip

/**
 * Help for screen readers (AC3 P5, P7): a control's tooltip text is its accessibleHelp, so the explanation a mouse user
 * sees is read too; an error shown for a field ([showError]) is its help while it shows. JavaFX thread only.
 */
object AccessibleHelp {
    private const val FOLLOWED = "stfuok.a11y.followsTooltip"
    private const val ERROR = "stfuok.a11y.error"

    /** Every control in [root], also inside tabs, groups and scroll panes not yet shown, follows its tooltip from now on. */
    fun fromTooltips(root: Node) = viewNodes(root).filterIsInstance<Control>().forEach(::follow)

    /** [error] is [control]'s help until it is null again; then its tooltip is. */
    fun showError(control: Control, error: String?) {
        control.properties[ERROR] = error
        update(control)
    }

    /** [note], shown next to [control] (an error, a count), is its help while it is not blank (AC3 P7). */
    fun showNote(control: Control, note: javafx.beans.value.ObservableValue<String?>) {
        val show = { showError(control, note.value?.takeIf { it.isNotBlank() }) }
        note.addListener { _, _, _ -> show() }
        show()
    }

    private fun follow(control: Control) {
        if (control.properties.putIfAbsent(FOLLOWED, true) != null) return
        val text = ChangeListener<String?> { _, _, _ -> update(control) }
        control.tooltipProperty().addListener { _, old: Tooltip?, new: Tooltip? ->
            old?.textProperty()?.removeListener(text)
            new?.textProperty()?.addListener(text)
            new?.let(::lasting)
            update(control)
        }
        control.tooltip?.textProperty()?.addListener(text)
        control.tooltip?.let(::lasting)
        update(control)
    }

    /**
     * AC4 P6 (WCAG 1.4.13): a tooltip stays while its control is pointed at (JavaFX hides it after 5 s) and waits 1.5 s
     * before it hides, so the pointer can move onto it; Esc closes it (JavaFX's popups do that themselves).
     */
    private fun lasting(tooltip: Tooltip) {
        tooltip.showDuration = javafx.util.Duration.INDEFINITE
        tooltip.hideDelay = javafx.util.Duration.millis(1500.0)
    }

    private fun update(control: Control) {
        control.accessibleHelp = control.properties[ERROR] as String? ?: control.tooltip?.text
    }
}

/** Every node of a view, also inside tabs, groups and scroll panes that have no skin yet (AC3); not inside a node that [stop]s. */
internal fun viewNodes(node: Node, stop: (Node) -> Boolean = { false }): Sequence<Node> =
    if (stop(node)) sequenceOf(node) else sequenceOf(node) + inside(node).flatMap { viewNodes(it, stop) }

private fun inside(node: Node): Sequence<Node> = when (node) {
    is TabPane -> node.tabs.asSequence().mapNotNull { it.content }
    is TitledPane -> listOfNotNull(node.graphic, node.content).asSequence()
    is ScrollPane -> listOfNotNull(node.content).asSequence()
    is SplitPane -> node.items.asSequence()
    is Accordion -> node.panes.asSequence()
    is ToolBar -> node.items.asSequence()
    is ButtonBar -> node.buttons.asSequence()
    is Parent -> node.childrenUnmodifiable.asSequence()
    else -> emptySequence()
}
