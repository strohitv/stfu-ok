package ink.stroh.stfuok.keys

import javafx.geometry.Bounds
import javafx.scene.Node
import javafx.scene.Scene
import javafx.scene.control.ScrollPane
import javafx.scene.control.Tab
import javafx.scene.control.TabPane
import javafx.scene.control.TextField
import javafx.scene.layout.VBox
import javafx.stage.Stage
import kotlin.test.Test
import kotlin.test.assertEquals

/** AC4 test 9, P5 (WCAG 2.4.11): a control that gets the focus inside a ScrollPane is scrolled into view. */
class FocusInViewTest {
    private fun fields() = (1..30).map { TextField("Feld $it") }

    /** On the JavaFX thread: whether [node] lies inside [pane]'s visible part. */
    private fun visible(node: Node, pane: ScrollPane): Boolean {
        val shown: Bounds = pane.localToScene(pane.layoutBounds)
        val bounds = node.localToScene(node.layoutBounds)
        return bounds.minY >= shown.minY - 0.5 && bounds.maxY <= shown.maxY + 0.5
    }

    private fun focusLast(root: (List<TextField>) -> Pair<javafx.scene.Parent, ScrollPane>): List<Boolean> = FxThread.run {
        val fields = fields()
        val (parent, pane) = root(fields)
        val stage = Stage().apply { scene = Scene(parent, 300.0, 150.0) }
        FocusInView.follow(stage.scene)
        stage.show()
        parent.applyCss()
        parent.layout()
        val before = visible(fields.last(), pane)
        fields.last().requestFocus()
        parent.layout()
        listOf(before, visible(fields.last(), pane)).also { stage.hide() }
    }

    @Test
    fun aFocusedFieldBelowTheVisiblePartIsScrolledIntoView() {
        val seen = focusLast { fields -> ScrollPane(VBox(*fields.toTypedArray())).let { it to it } }

        assertEquals(listOf(false, true), seen)
    }

    @Test
    fun alsoInsideATab() {
        val seen = focusLast { fields ->
            val pane = ScrollPane(VBox(*fields.toTypedArray()))
            TabPane(Tab("Allgemein", pane)) to pane
        }

        assertEquals(listOf(false, true), seen)
    }
}
