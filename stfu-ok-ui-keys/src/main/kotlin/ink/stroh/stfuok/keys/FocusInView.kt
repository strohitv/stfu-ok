package ink.stroh.stfuok.keys

import javafx.scene.Node
import javafx.scene.Scene
import javafx.scene.control.ScrollPane

/**
 * The focus is never hidden (AC4 P5, WCAG 2.4.11): JavaFX's ScrollPane does not scroll to a control that gets the
 * focus, so every ScrollPane around the new focus owner of a followed scene is scrolled until it shows the control.
 * JavaFX thread only.
 */
object FocusInView {
    fun follow(scene: Scene) {
        scene.focusOwnerProperty().addListener { _, _, owner -> owner?.let(::show) }
    }

    /** Scrolls every ScrollPane around [node], the innermost first, so that [node] is in its visible part. */
    fun show(node: Node) {
        generateSequence(node.parent) { it.parent }.filterIsInstance<ScrollPane>().forEach { pane -> scroll(pane, node) }
    }

    private fun scroll(pane: ScrollPane, node: Node) {
        val content = pane.content ?: return
        val viewport = pane.viewportBounds
        val inContent = content.sceneToLocal(node.localToScene(node.layoutBounds)) ?: return
        val whole = content.layoutBounds
        val extraHeight = whole.height - viewport.height
        if (extraHeight > 0) {
            val top = pane.vvalue * extraHeight
            val wanted = when {
                inContent.minY < top -> inContent.minY
                inContent.maxY > top + viewport.height -> inContent.maxY - viewport.height
                else -> top
            }
            pane.vvalue = (wanted / extraHeight).coerceIn(0.0, 1.0) * (pane.vmax - pane.vmin) + pane.vmin
        }
        val extraWidth = whole.width - viewport.width
        if (extraWidth > 0) {
            val left = pane.hvalue * extraWidth
            val wanted = when {
                inContent.minX < left -> inContent.minX
                inContent.maxX > left + viewport.width -> inContent.maxX - viewport.width
                else -> left
            }
            pane.hvalue = (wanted / extraWidth).coerceIn(0.0, 1.0) * (pane.hmax - pane.hmin) + pane.hmin
        }
    }
}
